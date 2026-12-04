// JVM test for rule 19, the forecast's packing suggestions.
// Card: protects=each threshold's edge, the suppression lists, the cap of 3 and table order;
// fails_when=an edge moves by one, a null value fires, "Poncho" hides the wind chip, or a 4th chip shows;
// no_claim=that the thresholds are good hiking advice (they come from the approved design doc)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SuggestionRulesTest {

    private fun day(minC: Int? = 15, maxC: Int? = 20, rainPct: Int? = 0, windKmh: Int? = 10, uv: Int? = 2) =
        DailyForecast(LocalDate.of(2026, 12, 12), minC, maxC, rainPct, windKmh, uv)

    @Test
    fun rain50FiresBothRainRows_49FiresNone() {
        assertEquals(listOf("Rain jacket", "Dry bag"), suggest(day(rainPct = 50), emptyList()))
        assertEquals(emptyList<String>(), suggest(day(rainPct = 49), emptyList()))
    }

    @Test
    fun min5FiresWarmLayerAndGloves_6DoesNot() {
        assertEquals(listOf("Warm layer", "Gloves"), suggest(day(minC = 5), emptyList()))
        assertEquals(emptyList<String>(), suggest(day(minC = 6), emptyList()))
    }

    @Test
    fun heatUvAndWindFireAtTheirEdges() {
        assertEquals(listOf("Extra water (1 L)"), suggest(day(maxC = 28), emptyList()))
        assertEquals(listOf("Sunscreen"), suggest(day(uv = 6), emptyList()))
        assertEquals(listOf("Windproof jacket"), suggest(day(windKmh = 40), emptyList()))
        assertEquals(emptyList<String>(), suggest(day(maxC = 27, uv = 5, windKmh = 39), emptyList()))
    }

    @Test
    fun nullValuesNeverFire() {
        assertEquals(emptyList<String>(), suggest(day(null, null, null, null, null), emptyList()))
    }

    @Test
    fun raincoatSuppressesRainAndWind_ponchoOnlyRain() {
        val stormy = day(rainPct = 70, windKmh = 45)
        assertEquals(listOf("Dry bag"), suggest(stormy, listOf("Raincoat")))
        assertEquals(listOf("Dry bag", "Windproof jacket"), suggest(stormy, listOf("Poncho")))
    }

    @Test
    fun neverMoreThanThree_inTableOrder() {
        val everything = day(minC = 0, maxC = 30, rainPct = 90, windKmh = 60, uv = 9)
        assertEquals(listOf("Rain jacket", "Dry bag", "Warm layer"), suggest(everything, emptyList()))
    }

    @Test
    fun matchingIgnoresCaseAndSpaces() {
        assertEquals(listOf("Dry bag"), suggest(day(rainPct = 70), listOf("  RAIN JACKET ")))
    }
}
