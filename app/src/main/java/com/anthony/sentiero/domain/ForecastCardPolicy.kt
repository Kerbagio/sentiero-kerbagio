// Domain layer (pure rule 18): decides what the forecast panel shows before any network call.
// Only Request leads to a fetch; Hidden, NoArea and TooFar are decided on the phone, so a
// past, completed, unplaced or far-off hike never hits the API. Plain Kotlin, JVM-tested.
package com.anthony.sentiero.domain

import java.time.LocalDate

sealed interface ForecastCard {
    data object Hidden : ForecastCard
    data object NoArea : ForecastCard
    data class TooFar(val availableFrom: LocalDate) : ForecastCard
    data class Request(val area: Area, val date: LocalDate) : ForecastCard
}

/** Open-Meteo forecasts today through today + 15, so a hike further out waits. */
const val FORECAST_DAYS_AHEAD = 15L

/** Checked in this order (rule 18.1-18.5). No area comes before "too far" (R3-15). */
fun forecastCard(hike: Hike, today: LocalDate): ForecastCard = when {
    hike.completedAt != null -> ForecastCard.Hidden                                              // 18.1
    hike.date.isBefore(today) -> ForecastCard.Hidden                                             // 18.2
    hike.area == null -> ForecastCard.NoArea                                                     // 18.3
    hike.date.isAfter(today.plusDays(FORECAST_DAYS_AHEAD)) ->
        ForecastCard.TooFar(hike.date.minusDays(FORECAST_DAYS_AHEAD))                            // 18.4
    else -> ForecastCard.Request(hike.area, hike.date)                                           // 18.5
}
