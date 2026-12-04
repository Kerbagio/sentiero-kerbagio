// Domain layer (pure rule 19): turns one day's forecast into at most 3 packing suggestions.
// It is a fixed table of thresholds, so it is plain Kotlin with no Android imports and is
// tested on the JVM. An item already on the list (by a few spellings) suppresses its row.
package com.anthony.sentiero.domain

private class Row(val item: String, val fires: (DailyForecast) -> Boolean, val suppressedBy: List<String>)

// Table order is the chip order. Null values never fire.
private val TABLE = listOf(
    Row("Rain jacket", { (it.rainPct ?: -1) >= 50 }, listOf("rain jacket", "raincoat", "rain coat", "poncho", "waterproof jacket")),
    Row("Dry bag", { (it.rainPct ?: -1) >= 50 }, listOf("dry bag", "waterproof bag")),
    Row("Warm layer", { it.minC != null && it.minC <= 5 }, listOf("warm layer", "fleece", "down jacket")),
    Row("Gloves", { it.minC != null && it.minC <= 5 }, listOf("gloves")),
    Row("Extra water (1 L)", { (it.maxC ?: Int.MIN_VALUE) >= 28 }, listOf("extra water")),
    Row("Sunscreen", { (it.uv ?: -1) >= 6 }, listOf("sunscreen", "sun cream")),
    // ENG-R11: a rain jacket also stops wind, a poncho doesn't.
    Row("Windproof jacket", { (it.windKmh ?: -1) >= 40 },
        listOf("windproof", "windbreaker", "rain jacket", "raincoat", "rain coat", "waterproof jacket")),
)

const val MAX_SUGGESTIONS = 3

/** The rows that fire for [daily] and that nothing in [labels] already covers, in table order. */
fun suggest(daily: DailyForecast, labels: List<String>): List<String> {
    val have = labels.map { it.trim().lowercase() }
    return TABLE
        .filter { row -> row.fires(daily) && row.suppressedBy.none { s -> have.any { h -> h.contains(s) } } }
        .map { it.item }
        .take(MAX_SUGGESTIONS)
}
