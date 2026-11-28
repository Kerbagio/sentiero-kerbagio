// JVM test for the skeleton rule and its match against the bundled place data.
// Card: protects=spellings that differ only in vowels, ch/sh/c, q/k, a final h, "el/al" or doubled
// letters reach one place, and an ambiguous or too-short skeleton matches nothing;
// fails_when=a rule changes so variants split apart, or two places start sharing a match;
// no_claim=every possible spelling (only these patterns are covered)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceSkeletonTest {

    @Test
    fun variantsShareOneSkeleton() {
        listOf("Baskinta", "Baskenta", "Beskenta", "Biskinta", "Beskinta").forEach { assertEquals("bsknt", placeSkeleton(it)) }
        listOf("Bsharri", "Bcharre", "Becharre", "Bsherri", "Bshari").forEach { assertEquals("bsr", placeSkeleton(it)) }
        listOf("Qartaba", "Kartaba", "Qartabah").forEach { assertEquals("krtb", placeSkeleton(it)) }
        listOf("Deir el Qamar", "Deir al Qamar", "Dayr al Qamar", "Deir-el-Kamar").forEach { assertEquals("drkmr", placeSkeleton(it)) }
        listOf("Kfardebian", "Kfar Debian", "Kfar Dibiane").forEach { assertEquals("kfrdbn", placeSkeleton(it)) }
        assertEquals(placeSkeleton("Zahle"), placeSkeleton("Zahleh"))
        assertEquals(placeSkeleton("Hadath"), placeSkeleton("Hadet"))
    }

    @Test
    fun anUnlistedSpellingFindsItsPlace() {
        // "Beskenta" is in no list: only the skeleton connects it to Open-Meteo's "Beskinta".
        assertEquals(SkeletonHit.Search("Beskinta"), skeletonMatch("Beskenta"))
    }

    @Test
    fun shortSkeletonsMatchNothing() {
        assertNull(skeletonMatch("Aya")) // skeleton "" — vowels only
        assertNull(skeletonMatch("Jounie")) // "jn": too short to be safe
    }
}
