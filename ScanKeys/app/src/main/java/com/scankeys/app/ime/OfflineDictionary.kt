package com.scankeys.app.ime

import android.content.Context
import com.scankeys.app.data.LearnedWordDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.math.max

/**
 * In-memory Trie-backed offline dictionary loaded asynchronously from
 * assets/dictionary_en.txt plus locally learned user words from Room.
 */
class OfflineDictionary {

    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        var isWord: Boolean = false
        var score: Int = 0
    }

    private val root = TrieNode()
    private val lock = ReentrantReadWriteLock()

    @Volatile
    private var isLoaded: Boolean = false

    /**
     * Loads the bundled English frequency list and local learned words off the main thread.
     */
    suspend fun load(context: Context, learnedWordDao: LearnedWordDao) {
        if (isLoaded) return
        withContext(Dispatchers.IO) {
            val baseWords = ArrayList<String>(3500)
            runCatching {
                context.assets.open(ASSET_FILE_NAME).bufferedReader().useLines { lines ->
                    lines.forEach { raw ->
                        val word = raw.trim().lowercase(Locale.ROOT)
                        if (word.isNotEmpty() && word.all { it.isLetter() }) {
                            baseWords.add(word)
                        }
                    }
                }
            }

            val learnedWords = runCatching { learnedWordDao.getTopLearnedWords() }.getOrDefault(emptyList())

            lock.write {
                baseWords.forEachIndexed { index, word ->
                    val frequencyScore = max(MIN_BASE_SCORE, MAX_BASE_SCORE - index * 15)
                    insertLocked(word, frequencyScore)
                }
                learnedWords.forEach { entity ->
                    val normalized = entity.word.trim().lowercase(Locale.ROOT)
                    if (normalized.length >= MIN_LEARN_LENGTH && normalized.all { it.isLetter() }) {
                        boostLocked(normalized, entity.count * LEARNED_BOOST_STEP)
                    }
                }
                isLoaded = true
            }
        }
    }

    /**
     * Returns up to [limit] prefix suggestions sorted by frequency/recency,
     * preserving uppercase first-letter or all-caps casing typed by the user.
     */
    fun getSuggestions(prefix: String, limit: Int = 5): List<String> {
        val cleanPrefix = prefix.trim()
        if (cleanPrefix.isEmpty() || limit <= 0) return emptyList()
        if (!cleanPrefix.all { it.isLetter() }) return emptyList()

        val lowerPrefix = cleanPrefix.lowercase(Locale.ROOT)

        val rawMatches: List<String> = lock.read {
            var node = root
            for (ch in lowerPrefix) {
                node = node.children[ch] ?: return emptyList()
            }

            val candidates = ArrayList<Pair<String, Int>>(32)
            val buffer = StringBuilder(lowerPrefix)
            collectWords(node, buffer, candidates)

            candidates
                .sortedWith(
                    compareByDescending<Pair<String, Int>> { it.second }
                        .thenBy { it.first.length }
                        .thenBy { it.first }
                )
                .take(limit)
                .map { it.first }
        }

        val allUpper = cleanPrefix.length >= 2 && cleanPrefix.all { it.isUpperCase() }
        val firstUpper = cleanPrefix.first().isUpperCase()

        return rawMatches.map { word ->
            when {
                allUpper -> word.uppercase(Locale.ROOT)
                firstUpper -> word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                }
                else -> word
            }
        }
    }

    /**
     * Learns a newly typed word (length >= 3) into the in-memory Trie immediately
     * and persists its usage count into Room asynchronously.
     */
    fun learnWord(
        rawWord: String,
        learnedWordDao: LearnedWordDao,
        scope: CoroutineScope
    ) {
        val cleaned = rawWord.trim()
        if (cleaned.length < MIN_LEARN_LENGTH || !cleaned.all { it.isLetter() }) return
        val normalized = cleaned.lowercase(Locale.ROOT)

        lock.write {
            boostLocked(normalized, LEARNED_BOOST_STEP)
        }

        scope.launch(Dispatchers.IO) {
            runCatching {
                learnedWordDao.recordWord(normalized, System.currentTimeMillis())
            }
        }
    }

    private fun insertLocked(word: String, score: Int) {
        var node = root
        for (ch in word) {
            node = node.children.getOrPut(ch) { TrieNode() }
        }
        node.isWord = true
        node.score = max(node.score, score)
    }

    private fun boostLocked(word: String, boost: Int) {
        var node = root
        for (ch in word) {
            node = node.children.getOrPut(ch) { TrieNode() }
        }
        if (!node.isWord) {
            node.isWord = true
            node.score = LEARNED_BASE_SCORE + boost
        } else {
            node.score += boost
        }
    }

    private fun collectWords(
        node: TrieNode,
        buffer: StringBuilder,
        out: MutableList<Pair<String, Int>>
    ) {
        if (node.isWord) {
            out.add(buffer.toString() to node.score)
        }

        for ((ch, child) in node.children) {
            buffer.append(ch)
            collectWords(child, buffer, out)
            buffer.deleteCharAt(buffer.length - 1)
        }
    }

    private companion object {
        const val ASSET_FILE_NAME = "dictionary_en.txt"
        const val MIN_LEARN_LENGTH = 3
        const val MAX_BASE_SCORE = 100_000
        const val MIN_BASE_SCORE = 1_000
        const val LEARNED_BASE_SCORE = 45_000
        const val LEARNED_BOOST_STEP = 500
    }
}
