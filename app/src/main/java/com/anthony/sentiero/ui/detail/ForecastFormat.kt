// UI layer (formatting): turns forecast numbers into the short text on the panel, in the units
// the user picked. Pure functions with no Compose code, so the "null shows as –" rule (CEO T1)
// and the °F / mph conversions are JVM-tested.
package com.anthony.sentiero.ui.detail

import com.anthony.sentiero.domain.Units
import com.anthony.sentiero.domain.celsiusToFahrenheit
import com.anthony.sentiero.domain.kmhToMph

/** Shown in place of any value Open-Meteo didn't send. */
const val MISSING = "–"

/** [c] is always Celsius; the °C | °F switch beside the values says which one is shown. */
fun formatTemp(c: Int?, units: Units = Units.METRIC): String =
    c?.let { "${if (units == Units.IMPERIAL) celsiusToFahrenheit(it) else it}°" } ?: MISSING

fun formatPercent(p: Int?): String = p?.let { "$it%" } ?: MISSING

/** [kmh] is always km/h, as Open-Meteo sends it. */
fun formatWind(kmh: Int?, units: Units = Units.METRIC): String =
    kmh?.let { if (units == Units.IMPERIAL) "${kmhToMph(it)} mph" else "$it km/h" } ?: MISSING

fun formatUv(uv: Int?): String = uv?.toString() ?: MISSING
