// JVM test for the forecast value formatting on the panel, in both unit systems.
// Card: protects=units, the °F / mph conversions and the "–" for missing values (CEO T1);
// fails_when=a null shows as "null" or "0", a unit is lost, or a conversion is off by one;
// no_claim=layout of the values line or that the switch is remembered (see HikeDetailViewModelTest)
package com.anthony.sentiero.ui.detail

import com.anthony.sentiero.domain.Units
import org.junit.Assert.assertEquals
import org.junit.Test

class ForecastFormatTest {

    @Test
    fun valuesGetUnitsAndNullsShowADash() {
        assertEquals("12°", formatTemp(12))
        assertEquals("-2°", formatTemp(-2))
        assertEquals("70%", formatPercent(70))
        assertEquals("25 km/h", formatWind(25))
        assertEquals("4", formatUv(4))
        assertEquals(listOf("–", "–", "–", "–"), listOf(formatTemp(null), formatPercent(null), formatWind(null), formatUv(null)))
    }

    @Test
    fun imperialShowsFahrenheitAndMph() {
        assertEquals("32°", formatTemp(0, Units.IMPERIAL))
        assertEquals("41°", formatTemp(5, Units.IMPERIAL))   // the Warm layer edge
        assertEquals("-4°", formatTemp(-20, Units.IMPERIAL))
        assertEquals("82°", formatTemp(28, Units.IMPERIAL))  // 82.4: the Extra water edge
        assertEquals("25 mph", formatWind(40, Units.IMPERIAL)) // 24.85: the Windproof edge
        assertEquals("0 mph", formatWind(0, Units.IMPERIAL))
        assertEquals(listOf("–", "–"), listOf(formatTemp(null, Units.IMPERIAL), formatWind(null, Units.IMPERIAL)))
    }
}
