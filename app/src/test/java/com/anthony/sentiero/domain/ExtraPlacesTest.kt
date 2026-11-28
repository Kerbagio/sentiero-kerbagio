// JVM test for the extra places Open-Meteo doesn't list (OpenStreetMap coordinates).
// Card: protects=Baskinta, Qadisha and the other gaps can be found by common spellings, and the
// bundled data stays sane (inside Lebanon, normalized, unique); fails_when=a spelling stops
// matching, a 2-letter prefix floods the list, or a typo moves a place out of Lebanon;
// no_claim=that the coordinates are the exact village centre (checked by hand against OSM)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraPlacesTest {

    private fun names(places: List<Place>) = places.map { it.name }

    @Test
    fun spellingsFindThePlaceExactly() {
        assertEquals(listOf("Baskinta"), names(extraPlaceMatches("Baskenta").exact))
        assertEquals(listOf("Qadisha Valley"), names(extraPlaceMatches("Kadisha").exact))
        assertEquals(listOf("Chouwen"), names(extraPlaceMatches("  CHOUANE ").exact))
        assertEquals(listOf("Diman"), names(extraPlaceMatches("Dimane").exact))
    }

    @Test
    fun aPrefixIsAPartialMatchAndShortTextMatchesNothing() {
        val m = extraPlaceMatches("Laql")
        assertEquals(emptyList<String>(), names(m.exact))
        assertEquals(listOf("Laqlouq"), names(m.partial))
        assertEquals(ExtraMatches(emptyList(), emptyList()), extraPlaceMatches("La"))
        assertEquals(ExtraMatches(emptyList(), emptyList()), extraPlaceMatches("Faraya")) // Open-Meteo has it
    }

    @Test
    fun aPlaceBecomesAnAreaLikeTheOthers() {
        val baskinta = extraPlaceMatches("Baskinta").exact.single()
        assertEquals("Mount Lebanon, Lebanon", baskinta.subtitle)
        assertEquals("Baskinta, Mount Lebanon", baskinta.toArea().label)
    }

    @Test
    fun dataIsInsideLebanonNormalizedAndUnique() {
        EXTRA_PLACES.forEach { p ->
            assertTrue("${p.name} lat", p.latitude in 33.0..34.75)
            assertTrue("${p.name} lon", p.longitude in 35.0..36.7)
            assertTrue("${p.name} has its own name as a spelling", normalizePlaceName(p.name) in p.spellings)
            p.spellings.forEach { assertEquals("'$it' not normalized", normalizePlaceName(it), it) }
        }
        assertEquals(EXTRA_PLACES.size, EXTRA_PLACES.map { it.name }.toSet().size)
    }
}
