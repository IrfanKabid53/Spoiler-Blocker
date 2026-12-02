package com.spoilershield.engine

import com.spoilershield.data.Category
import com.spoilershield.data.Keywords
import com.spoilershield.data.MaskMode
import com.spoilershield.data.Profile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordMatcherTest {
    private fun profile(vararg kw: String) = Profile(
        "p1", "DOOMSDAY", Category.MOVIE, kw.toList(), emptySet(),
        MaskMode.CONTENT_SHIELD, 0xFF8B5CF6, true, null, 0L
    )

    @Test fun caseInsensitive() {
        val m = KeywordMatcher(listOf(profile("Doctor Doom")), true)
        assertEquals(listOf("Doctor Doom"), m.match("DOCTOR DOOM is the villain").single().terms)
    }

    @Test fun punctuationIsEquivalentToSpaces() {
        val m = KeywordMatcher(listOf(profile("Avengers: Doomsday")), true)
        assertTrue(m.match("avengers doomsday trailer").isNotEmpty())
        assertTrue(m.match("Avengers-Doomsday!").isNotEmpty())
    }

    @Test fun wholeWordRejectsSubstrings() {
        val m = KeywordMatcher(listOf(profile("RDJ")), true)
        assertTrue(m.match("RDJX walked in").isEmpty())
        assertTrue(m.match("rdj is back").isNotEmpty())
    }

    @Test fun partialMatchingFindsSubstrings() {
        val m = KeywordMatcher(listOf(profile("doom")), false)
        assertTrue(m.match("Doomsday").isNotEmpty())
    }

    @Test fun multipleKeywordsInOneText() {
        val m = KeywordMatcher(listOf(profile("Doctor Doom", "Ending", "Leak")), true)
        val hit = m.match("The ending was a leak about Doctor Doom").single()
        assertEquals(3, hit.terms.size)
    }

    @Test fun noMatchReturnsEmpty() {
        val m = KeywordMatcher(listOf(profile("Doctor Doom")), true)
        assertTrue(m.match("Nice weather today").isEmpty())
    }

    @Test fun accentsAreStripped() {
        val m = KeywordMatcher(listOf(profile("Café")), true)
        assertTrue(m.match("cafe time").isNotEmpty())
    }

    @Test fun parseSplitsCommasAndNewlines() {
        assertEquals(listOf("a", "b", "c d"), Keywords.parse("a, b\nc d"))
    }

    @Test fun duplicateDetection() {
        val r = Keywords.add(listOf("Doctor Doom"), listOf("doctor doom", "RDJ", "rdj!"))
        assertEquals(1, r.added)
        assertEquals(2, r.duplicates)
        assertEquals(listOf("Doctor Doom", "RDJ"), r.list)
    }

    @Test fun scheduleWindowWrapsMidnight() {
        assertTrue(ProtectionPolicy.inWindow(23 * 60 + 30, 22 * 60, 6 * 60))
        assertTrue(ProtectionPolicy.inWindow(5 * 60, 22 * 60, 6 * 60))
        assertTrue(!ProtectionPolicy.inWindow(12 * 60, 22 * 60, 6 * 60))
    }
}
