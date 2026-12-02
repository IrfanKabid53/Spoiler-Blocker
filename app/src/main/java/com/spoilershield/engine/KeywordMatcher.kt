package com.spoilershield.engine

import com.spoilershield.data.MaskMode
import com.spoilershield.data.Profile
import java.text.Normalizer

data class SpoilerHit(val profileId: String, val profileName: String, val terms: List<String>, val level: MaskMode)

/**
 * Pure-Kotlin keyword engine (no Android or UI dependencies).
 * Text and keywords are normalised (lowercase, accents stripped, punctuation -> single space), so
 * "Avengers: Doomsday", "avengers doomsday" and "AVENGERS-DOOMSDAY" are equivalent phrases.
 * wholeWord=true  -> matches whole words/phrases ("RDJ" does not match "RDJX")
 * wholeWord=false -> partial matching ("doom" matches "Doomsday")
 */
class KeywordMatcher(profiles: List<Profile>, private val wholeWord: Boolean) {
    private class Entry(val profile: Profile, val terms: List<Pair<String, String>>)

    private val entries: List<Entry> = profiles.map { p ->
        Entry(p, p.keywords.mapNotNull { k ->
            val n = normalize(k)
            if (n.isEmpty()) null else k to (if (wholeWord) " $n " else n)
        })
    }.filter { it.terms.isNotEmpty() }

    val isEmpty get() = entries.isEmpty()

    fun match(text: CharSequence): List<SpoilerHit> {
        if (entries.isEmpty() || text.length < 2) return emptyList()
        val n = normalize(text.toString())
        if (n.isEmpty()) return emptyList()
        val hay = if (wholeWord) " $n " else n
        var out: ArrayList<SpoilerHit>? = null
        for (e in entries) {
            var found: ArrayList<String>? = null
            for ((orig, needle) in e.terms) {
                if (hay.contains(needle)) (found ?: ArrayList<String>().also { found = it }).add(orig)
            }
            found?.let {
                (out ?: ArrayList<SpoilerHit>().also { o -> out = o }).add(SpoilerHit(e.profile.id, e.profile.name, it, e.profile.level))
            }
        }
        return out ?: emptyList()
    }

    companion object {
        fun normalize(s: String): String {
            val d = Normalizer.normalize(s, Normalizer.Form.NFD)
            val sb = StringBuilder(d.length)
            var lastSpace = true
            for (ch in d) {
                val t = Character.getType(ch)
                if (t == Character.NON_SPACING_MARK.toInt()) continue
                if (Character.isLetterOrDigit(ch)) { sb.append(ch.lowercaseChar()); lastSpace = false }
                else if (!lastSpace) { sb.append(' '); lastSpace = true }
            }
            return sb.toString().trim()
        }
    }
}
