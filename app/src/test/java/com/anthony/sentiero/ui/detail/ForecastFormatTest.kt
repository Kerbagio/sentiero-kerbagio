// JVM test for the forecast value formatting on the panel.
// Card: protects=units and the "–" for missing values (CEO T1); fails_when=a null shows as
// "null" or "0", or a unit is lost; no_claim=layout of the values line
package com.anthony.sentiero.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class ForecastFormatTest {

    @Test
    fun valuesGetUnitsAndNullsShowADash() {
        assertEquals("12°", formatTemp(12))
        assertEquals("-2°", formatTemp(-2))
        assertEquals("70%", formatPercent(70))
        assertEquals("25 km/h", formatKmh(25))
        assertEquals("4", formatUv(4))
        assertEquals(listOf("–", "–", "–", "–"), listOf(formatTemp(null), formatPercent(null), formatKmh(null), formatUv(null)))
    }
}
