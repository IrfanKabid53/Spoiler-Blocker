package com.spoilershield.data

import com.spoilershield.engine.KeywordMatcher

object Keywords {
    /** Splits raw input on commas, semicolons and newlines. */
    fun parse(raw: String): List<String> =
        raw.split(',', ';', '\n', '\r').map { it.trim().trim('"') }.filter { it.isNotEmpty() }.map { it.take(80) }

    data class AddResult(val list: List<String>, val added: Int, val duplicates: Int)

    /** Adds keywords, skipping duplicates (case/punctuation-insensitive). */
    fun add(existing: List<String>, incoming: List<String>): AddResult {
        val seen = existing.map { KeywordMatcher.normalize(it) }.toMutableSet()
        val out = existing.toMutableList()
        var added = 0
        var dup = 0
        for (k in incoming) {
            val n = KeywordMatcher.normalize(k)
            if (n.isEmpty()) continue
            if (seen.add(n)) { out += k; added++ } else dup++
        }
        return AddResult(out, added, dup)
    }
}
