// JVM test for Trails.kt (decision 13).
// Card: protects=trail lengths, grades, walking times, the hiker's place and the prefilled area;
// fails_when=the distance formula breaks, a gap is lost, or a grade or time rule
// changes; no_claim=that the OpenStreetMap lines and heights match the real trails
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TrailRulesTest {

    private fun trail(climbM: Int = 0, vararg segments: List<LatLon>) = Trail(
        "6", "LMT 6", "Ehden to Qannoubine", "Ehden", "North Lebanon", climbM, descentM = 0, near = emptyList(),
        segments = segments.toList(),
    )

    /** A straight trail of [km] going south. */
    private fun straight(km: Double, climbM: Int) =
        trail(climbM, listOf(LatLon(34.29, 35.96), LatLon(34.29 - km / 111.195, 35.96)))

    @Test
    fun aHundredthOfADegreeOfLatitudeIsAbout1112Metres() {
        assertEquals(1.112, haversineKm(LatLon(34.0, 35.8), LatLon(34.01, 35.8)), 0.005)
    }

    @Test
    fun aGapBetweenTwoSegmentsCountsAsAStraightLine() {
        val first = listOf(LatLon(34.00, 35.8), LatLon(34.01, 35.8))
        val second = listOf(LatLon(34.05, 35.8), LatLon(34.06, 35.8)) // starts 4.4 km further on

        assertEquals(6.67, trailLengthKm(trail(0, first, second)), 0.01)
        assertEquals(listOf(listOf(first.last(), second.first())), trail(0, first, second).gaps)
    }

    @Test
    fun theGradeFollowsTheShenandoahRating() {
        // The park's own example: 10 miles with 2,200 feet of climb rates 209.8, "Very strenuous".
        assertEquals(TrailGrade.VERY_HARD, trailGrade(straight(16.09, climbM = 671)))
        assertEquals(TrailGrade.HARD, trailGrade(straight(12.0, climbM = 600)))     // 171
        assertEquals(TrailGrade.MODERATE, trailGrade(straight(8.7, climbM = 390)))  // 118
        assertEquals(TrailGrade.EASY, trailGrade(straight(5.0, climbM = 150)))      // 55
    }

    @Test
    fun walkingTimeCountsDistanceAndClimbToTheNearestHalfHour() {
        assertEquals(180, walkingMinutes(straight(8.7, climbM = 390))) // 130 + 39 minutes
        assertEquals(120, walkingMinutes(straight(8.0, climbM = 0)))
        assertEquals(30, walkingMinutes(straight(0.2, climbM = 0)))    // never zero
    }

    @Test
    fun theHikerStandsHalfwayAndTheAreaIsTheStart() {
        val points = (0..10).map { LatLon(34.30 - it * 0.01, 35.96) }

        assertEquals(34.25, trailMiddle(trail(0, points)).latitude, 0.0001)
        assertEquals(Area("Ehden, North Lebanon", 34.30, 35.96), trail(0, points).toArea())
    }
}
