// JVM test for the bundled Lebanese spelling table (decision 14, from GeoNames + hand-checked).
// Card: protects=common spellings ("Bcharre", "Baskinta", "Jbeil") reach the name Open-Meteo knows,
// however they are capitalized or accented, and other text passes through untouched;
// fails_when=a variant stops mapping, a real name is rewritten, or the file has unusable keys;
// no_claim=that Open-Meteo still uses these names (checked when tools/build_place_data.py ran)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceAliasesTest {

    @Test
    fun commonSpellingsMapToTheKnownOne() {
        listOf("Bcharre", "Becharre", "Bcharri", "Bsharre", "Besherri").forEach { assertEquals("Bsharri", placeSearchQuery(it)) }
        listOf("Baskinta", "Biskinta", "Baskenta").forEach { assertEquals("Beskinta", placeSearchQuery(it)) }
        assertEquals("Byblos", placeSearchQuery("Jbeil"))
        assertEquals("Ehden", placeSearchQuery("Ihdin"))
        assertEquals("Beirut", placeSearchQuery("Beyrouth"))
        assertEquals("Hadet ej Jobbe", placeSearchQuery("Hadath el Jebbeh")) // hand-checked entry
    }

    @Test
    fun caseAccentsHyphensAndSpacesDontMatter() {
        assertEquals("Bsharri", placeSearchQuery("  BÉCHARRÉ "))
        assertEquals("Deir el Qamar", placeSearchQuery("Deir-al-Qamar"))
        assertEquals("Kfardebian", placeSearchQuery("kfar   debian"))
    }

    @Test
    fun anythingElsePassesThroughTrimmed() {
        // (A real name is never rewritten anyway: the repository searches the typed text first.)
        assertEquals("Bsh", placeSearchQuery(" Bsh ")) // a prefix still searches as typed
        assertEquals("Laqlouq", placeSearchQuery("Laqlouq")) // an extra place, not an alias
    }

    @Test
    fun tableIsUsable() {
        val known = PlaceData.knownNames.toSet()
        assertTrue(PlaceData.aliases.size > 7000)
        PlaceData.aliases.forEach { (spelling, name) ->
            assertEquals("'$spelling' not normalized", normalizePlaceName(spelling), spelling)
            assertTrue("'$name' is not a name Open-Meteo knows", name in known)
        }
    }
}
