// JVM test for the Lebanese spelling table (decision 14).
// Card: protects=common spellings ("Bcharre", "Jbeil") reach the place Open-Meteo knows, however
// they are capitalized or accented, and other text passes through untouched; fails_when=a variant
// stops mapping, a known name is rewritten, or a table key can never match;
// no_claim=that Open-Meteo still uses these spellings (checked against the live API on 28 Nov)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceAliasesTest {

    @Test
    fun commonSpellingsMapToTheKnownOne() {
        listOf("Bcharre", "Becharre", "Bcharri", "Bsharre").forEach { assertEquals("Bsharri", placeSearchQuery(it)) }
        assertEquals("Byblos", placeSearchQuery("Jbeil"))
        assertEquals("Ehden", placeSearchQuery("Ihdin"))
        assertEquals("Baruk", placeSearchQuery("Barouk"))
        assertEquals("Hadet ej Jobbe", placeSearchQuery("Hadath el Jebbeh"))
    }

    @Test
    fun caseAccentsHyphensAndSpacesDontMatter() {
        assertEquals("Bsharri", placeSearchQuery("  BÉCHARRÉ "))
        assertEquals("Deir el Qamar", placeSearchQuery("Deir-al-Qamar"))
        assertEquals("Kfardebian", placeSearchQuery("kfar   debian"))
    }

    @Test
    fun anythingElsePassesThroughTrimmed() {
        assertEquals("Faraya", placeSearchQuery(" Faraya "))
        assertEquals("Bsh", placeSearchQuery("Bsh")) // a prefix still searches as typed
        assertEquals("Baskinta", placeSearchQuery("Baskinta")) // not in Open-Meteo: no alias to invent
    }

    @Test
    fun tableIsConsistent() {
        val keys = ALIASES_BY_PLACE.values.flatten()
        // Every key is stored normalized, otherwise it could never match typed text.
        keys.forEach { assertEquals("key '$it' is not normalized", normalizePlaceName(it), it) }
        // No spelling points to two places, and no target is itself a key (no chains).
        assertEquals(keys.size, keys.toSet().size)
        val targets = ALIASES_BY_PLACE.keys.map { normalizePlaceName(it) }
        assertTrue(targets.none { it in keys.toSet() })
    }
}
