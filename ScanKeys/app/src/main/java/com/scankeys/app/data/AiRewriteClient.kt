package com.scankeys.app.data

import com.scankeys.app.ui.theme.AiProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets

/**
 * Available tone and rewrite transformations for the inline AI assistant.
 */
enum class AiTone(
    val label: String,
    val instruction: String
) {
    FIX_GRAMMAR(
        label = "Fix Grammar",
        instruction = "Fix grammar, spelling, and punctuation mistakes while preserving the original meaning and tone."
    ),
    FORMAL(
        label = "Formal",
        instruction = "Rewrite the text in a clear, polite, professional tone."
    ),
    CASUAL(
        label = "Casual",
        instruction = "Rewrite the text in a relaxed, natural, conversational tone."
    ),
    FRIENDLY(
        label = "Friendly",
        instruction = "Rewrite the text in a warm, helpful, friendly tone."
    ),
    SHORTEN(
        label = "Shorten",
        instruction = "Shorten the text to be concise and direct while keeping every essential detail."
    ),
    MANGLISH_TO_ENGLISH(
        label = "Manglish → Eng",
        instruction = "Translate the Manglish (Malayalam written in Latin script or Malayalam-English code-mixed text) into clear, natural English."
    )
}

/**
 * Credentials and model configuration passed to AiRewriteClient.
 */
data class AiConfig(
    val provider: AiProvider,
    val apiKey: String,
    val model: String
)

/**
 * Zero-dependency REST client for BYOK AI text rewriting using HttpURLConnection and org.json.
 * Network calls happen exclusively on Dispatchers.IO when explicitly triggered by the user.
 */
object AiRewriteClient {

    private const val SYSTEM_PROMPT =
        "You are an inline mobile keyboard writing assistant. " +
            "Follow the user's tone instruction strictly. " +
            "Return ONLY the rewritten text with no surrounding quotes, no explanations, and no markdown preamble."

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 25_000

    suspend fun rewriteText(
        text: String,
        tone: AiTone,
        config: AiConfig
    ): Result<String> {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("No text available to rewrite."))
        }
        val userPrompt = "Instruction: ${tone.instruction}\n\nText:\n$cleanText"
        return executeCompletion(
            systemPrompt = SYSTEM_PROMPT,
            userPrompt = userPrompt,
            config = config,
            temperature = 0.3
        ).map { sanitizeModelOutput(it) }
    }

    suspend fun testConnection(config: AiConfig): Result<String> {
        return executeCompletion(
            systemPrompt = "Reply with only the word OK.",
            userPrompt = "Connection check.",
            config = config,
            temperature = 0.0
        ).map {
            val modelName = config.model.trim().ifEmpty { config.provider.defaultModel }
            "Connected to ${config.provider.displayName} ($modelName)"
        }
    }

    private suspend fun executeCompletion(
        systemPrompt: String,
        userPrompt: String,
        config: AiConfig,
        temperature: Double
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = config.apiKey.trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("API key is empty. Add your free API key in Settings.")
            )
        }
        val model = config.model.trim().ifEmpty { config.provider.defaultModel }

        runCatching {
            when (config.provider) {
                AiProvider.GEMINI -> callGemini(
                    apiKey = apiKey,
                    model = model,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    temperature = temperature
                )

                AiProvider.OPENROUTER -> callOpenRouter(
                    apiKey = apiKey,
                    model = model,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    temperature = temperature
                )
            }
        }.recoverCatching { throwable ->
            val friendly = when (throwable) {
                is UnknownHostException -> "Offline or DNS unavailable. Check your internet connection."
                is SocketTimeoutException -> "Request timed out. Please try again."
                else -> throwable.message ?: "Unexpected AI request error."
            }
            throw IllegalStateException(friendly, throwable)
        }
    }

    private fun callGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Double
    ): String {
        val encodedModel = URLEncoder.encode(model, StandardCharsets.UTF_8.name())
        val encodedKey = URLEncoder.encode(apiKey, StandardCharsets.UTF_8.name())
        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().put("temperature", temperature)
            )
        }

        val responseText = postJson(
            urlString = endpoint,
            bodyJson = payload.toString(),
            headers = emptyMap()
        )

        val root = JSONObject(responseText)
        val candidates = root.optJSONArray("candidates")
        val firstCandidate = candidates?.optJSONObject(0)
            ?: throw IllegalStateException("Gemini returned no candidates.")
        val parts = firstCandidate.optJSONObject("content")?.optJSONArray("parts")
        val text = parts?.optJSONObject(0)?.optString("text")?.trim()
        if (text.isNullOrEmpty()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return text
    }

    private fun callOpenRouter(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Double
    ): String {
        val endpoint = "https://openrouter.ai/api/v1/chat/completions"

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }
        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", temperature)
        }

        val responseText = postJson(
            urlString = endpoint,
            bodyJson = payload.toString(),
            headers = mapOf(
                "Authorization" to "Bearer $apiKey",
                "HTTP-Referer" to "https://scankeys.app",
                "X-Title" to "SBoard"
            )
        )

        val root = JSONObject(responseText)
        val choices = root.optJSONArray("choices")
        val messageContent = choices
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.trim()
        if (messageContent.isNullOrEmpty()) {
            throw IllegalStateException("OpenRouter returned an empty response.")
        }
        return messageContent
    }

    private fun postJson(
        urlString: String,
        bodyJson: String,
        headers: Map<String, String>
    ): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doInput = true
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }

        return try {
            OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(bodyJson)
                writer.flush()
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (status !in 200..299) {
                throw IllegalStateException(parseErrorMessage(status, body))
            }
            body
        } finally {
            connection.disconnect()
        }
    }

    private fun parseErrorMessage(statusCode: Int, rawBody: String): String {
        val parsed = runCatching {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()

        return parsed?.let { "HTTP $statusCode: $it" }
            ?: if (rawBody.isNotBlank()) "HTTP $statusCode: ${rawBody.take(180)}" else "HTTP $statusCode error"
    }

    private fun sanitizeModelOutput(raw: String): String {
        var result = raw.trim()
        if (result.startsWith("```") && result.endsWith("```") && result.length >= 6) {
            val firstNewline = result.indexOf('\n')
            result = if (firstNewline in 3 until result.length - 3) {
                result.substring(firstNewline + 1, result.length - 3).trim()
            } else {
                result.removePrefix("```").removeSuffix("```").trim()
            }
        }
        return result
    }
}
