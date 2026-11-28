// UI layer (formatting): turns forecast numbers into the short text on the panel.
// Pure functions with no Compose code, so the "null shows as –" rule (CEO T1) is JVM-tested.
package com.anthony.sentiero.ui.detail

/** Shown in place of any value Open-Meteo didn't send. */
const val MISSING = "–"

fun formatTemp(c: Int?): String = c?.let { "$it°" } ?: MISSING
fun formatPercent(p: Int?): String = p?.let { "$it%" } ?: MISSING
fun formatKmh(k: Int?): String = k?.let { "$it km/h" } ?: MISSING
fun formatUv(uv: Int?): String = uv?.toString() ?: MISSING
