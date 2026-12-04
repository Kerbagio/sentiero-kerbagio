// Domain layer: the units the forecast is shown in (°C + km/h, or °F + mph).
// Only the display converts: the forecast and the suggestion rules stay metric, so a chip
// fires on the same day whatever the user picked. Plain Kotlin, JVM-tested.
package com.anthony.sentiero.domain

import kotlin.math.roundToInt

enum class Units { METRIC, IMPERIAL }

/** From the already-rounded Celsius (decision 2), rounded half up again: 5 °C shows as 41 °F. */
fun celsiusToFahrenheit(c: Int): Int = (c * 9.0 / 5.0 + 32.0).roundToInt()

fun kmhToMph(kmh: Int): Int = (kmh / 1.609344).roundToInt()
