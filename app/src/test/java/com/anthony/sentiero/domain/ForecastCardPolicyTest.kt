// JVM test for rule 18, the forecast panel decision, with a fixed "today".
// Card: protects=which hikes may call the forecast API and the 16-day edge; fails_when=a completed,
// past or unplaced hike requests, the edge moves by a day, or NoArea loses to TooFar;
// no_claim=Open-Meteo's real horizon (assumed 16 days, from its docs)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ForecastCardPolicyTest {

    private val today = LocalDate.of(2026, 11, 28)
    private val bsharri = Area("Bsharri, North Lebanon", 34.25, 36.01)

    private fun hike(date: LocalDate, area: Area? = bsharri, completedAt: Instant? = null) =
        Hike("h", "Qadisha Valley", date, Difficulty.MODERATE, area = area, completedAt = completedAt)

    @Test
    fun completedIsHidden() {
        val done = hike(today.plusDays(2), completedAt = Instant.parse("2026-11-28T10:00:00Z"))
        assertEquals(ForecastCard.Hidden, forecastCard(done, today))
    }

    @Test
    fun pastIsHidden() {
        assertEquals(ForecastCard.Hidden, forecastCard(hike(today.minusDays(1)), today))
    }

    @Test
    fun noAreaIsNoAreaEvenWhenFarAway() {
        assertEquals(ForecastCard.NoArea, forecastCard(hike(today.plusDays(30), area = null), today))
    }

    @Test
    fun todayRequests() {
        assertEquals(ForecastCard.Request(bsharri, today), forecastCard(hike(today), today))
    }

    @Test
    fun todayPlus15Requests() {
        val date = today.plusDays(15)
        assertEquals(ForecastCard.Request(bsharri, date), forecastCard(hike(date), today))
    }

    @Test
    fun todayPlus16IsTooFarUntilTomorrow() {
        val date = today.plusDays(16)
        assertEquals(ForecastCard.TooFar(today.plusDays(1)), forecastCard(hike(date), today))
    }
}
