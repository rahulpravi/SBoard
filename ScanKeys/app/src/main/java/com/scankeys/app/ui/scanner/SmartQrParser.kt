package com.scankeys.app.ui.scanner

import com.scankeys.app.ime.SmartQrChip
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

/**
 * Offline parser for UPI payment URIs and Wi-Fi QR payloads.
 * Extracts individual quick-tap chips so users can paste only the needed field.
 */
object SmartQrParser {

    fun parse(rawContent: String): List<SmartQrChip> {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return emptyList()

        return when {
            trimmed.startsWith("upi://pay", ignoreCase = true) ||
                trimmed.startsWith("upi://", ignoreCase = true) -> parseUpi(trimmed)
            trimmed.startsWith("WIFI:", ignoreCase = true) -> parseWifi(trimmed)
            else -> emptyList()
        }
    }

    private fun parseUpi(raw: String): List<SmartQrChip> {
        val queryStart = raw.indexOf('?')
        if (queryStart == -1 || queryStart == raw.lastIndex) return emptyList()

        val query = raw.substring(queryStart + 1)
        val params = LinkedHashMap<String, String>()
        query.split('&').forEach { pair ->
            if (pair.isEmpty()) return@forEach
            val eq = pair.indexOf('=')
            val key = decodeComponent(if (eq >= 0) pair.substring(0, eq) else pair).lowercase()
            val value = if (eq >= 0) decodeComponent(pair.substring(eq + 1)) else ""
            if (key.isNotEmpty() && value.isNotEmpty()) {
                params[key] = value
            }
        }

        val chips = ArrayList<SmartQrChip>(4)
        params["pa"]?.let { pa -> chips.add(SmartQrChip(label = "UPI: $pa", value = pa)) }
        params["pn"]?.let { pn -> chips.add(SmartQrChip(label = "Name: $pn", value = pn)) }
        params["am"]?.let { am -> chips.add(SmartQrChip(label = "Amt: $am", value = am)) }

        if (chips.isEmpty()) return emptyList()
        chips.add(SmartQrChip(label = "Full QR", value = raw))
        return chips
    }

    private fun parseWifi(raw: String): List<SmartQrChip> {
        val body = raw.substring(5) // strip "WIFI:"
        val fields = LinkedHashMap<String, String>()

        val current = StringBuilder()
        var escaped = false
        for (ch in body) {
            if (escaped) {
                current.append(ch)
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == ';') {
                addWifiField(current.toString(), fields)
                current.clear()
            } else {
                current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            addWifiField(current.toString(), fields)
        }

        val chips = ArrayList<SmartQrChip>(3)
        fields["P"]?.takeIf { it.isNotEmpty() }?.let { pass ->
            chips.add(SmartQrChip(label = "Pass: $pass", value = pass))
        }
        fields["S"]?.takeIf { it.isNotEmpty() }?.let { ssid ->
            chips.add(SmartQrChip(label = "WiFi: $ssid", value = ssid))
        }

        if (chips.isEmpty()) return emptyList()
        chips.add(SmartQrChip(label = "Full QR", value = raw))
        return chips
    }

    private fun addWifiField(token: String, out: MutableMap<String, String>) {
        val colon = token.indexOf(':')
        if (colon <= 0) return
        val key = token.substring(0, colon).trim().uppercase()
        val value = token.substring(colon + 1)
        if (key.isNotEmpty() && value.isNotEmpty()) {
            out[key] = value
        }
    }

    private fun decodeComponent(value: String): String {
        return runCatching {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name()).trim()
        }.getOrElse { value.trim() }
    }
}
