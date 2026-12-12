// JVM test for Landmarks.kt (decision 13).
// Card: protects=trail lengths, walking times, titles and the prefilled area label; fails_when=the distance
// formula breaks, a gap is counted as trail, or a title repeats itself; no_claim=that the
// OpenStreetMap lines match the real trails
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TrailRulesTest {

    private fun trail(name: String = "Lebanon Mountain Trail", ref: String? = null, vararg segments: List<LatLon>) =
        Trail(1, name, ref, 0.0, segments.toList())

    @Test
    fun aHundredthOfADegreeOfLatitudeIsAbout1112Metres() {
        assertEquals(1.112, haversineKm(LatLon(34.0, 35.8), LatLon(34.01, 35.8)), 0.005)
    }

    @Test
    fun theGapBetweenTwoSegmentsDoesNotCount() {
        val first = listOf(LatLon(34.00, 35.8), LatLon(34.01, 35.8))
        val second = listOf(LatLon(34.05, 35.8), LatLon(34.06, 35.8)) // starts 4.4 km further on

        assertEquals(2.224, trailLengthKm(trail(segments = arrayOf(first, second))), 0.01)
    }

    @Test
    fun walkingTimeIsThreeKilometresAnHourToTheNearestHalfHour() {
        fun northKm(km: Double) = trail(segments = arrayOf(listOf(LatLon(34.0, 35.8), LatLon(34.0 + km / 111.195, 35.8))))

        assertEquals(180, walkingMinutes(northKm(8.6))) // 2 h 52 min
        assertEquals(150, walkingMinutes(northKm(7.0))) // 2 h 20 min
        assertEquals(30, walkingMinutes(northKm(0.2)))  // never zero
    }

    @Test
    fun titleAndAreaLabel() {
        assertEquals("LMT 6 · Lebanon Mountain Trail", trailTitle(trail(ref = "LMT 6")))
        assertEquals("Lebanon Mountain Trail", trailTitle(trail()))
        assertEquals("LMT 6", trailTitle(trail(name = "LMT 6", ref = "LMT 6")))

        val qadisha = Landmark("qadisha-valley", "Qadisha Valley", "North Lebanon", 34.28182, 35.95475, emptyList())
        assertEquals(Area("Qadisha Valley, North Lebanon", 34.28182, 35.95475), qadisha.toArea())
    }
}
