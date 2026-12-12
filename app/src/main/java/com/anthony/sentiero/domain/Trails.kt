// Domain layer (pure rules): the marked hiking trails on the Map tab (decision 13), how hard each
// one is and how long it takes. It is plain Kotlin with no Android or MapLibre imports, so every
// number shown on the map is tested on the JVM.
package com.anthony.sentiero.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val latitude: Double, val longitude: Double)

/** A famous place, shown as a name on the map. */
data class Spot(val name: String, val position: LatLon)

/**
 * One marked trail, from its start to its finish. OpenStreetMap can have gaps in a trail, so it is
 * a list of [segments] in walking order. [place] is the village at the start, used for the forecast.
 */
data class Trail(
    val id: String,
    val ref: String?,        // "LMT 6": section 6 of the Lebanon Mountain Trail
    val title: String,       // "Ehden to Qannoubine"
    val place: String,
    val region: String,
    val climbM: Int,
    val descentM: Int,
    val near: List<String>,  // famous spots within 4 km
    val segments: List<List<LatLon>>,
    val warning: Boolean = false, // official travel advice warns against going to this area
) {
    val start: LatLon get() = segments.first().first()
    val finish: LatLon get() = segments.last().last()

    /** The holes in the map data, as straight lines from one segment to the next. Under 50 m isn't worth showing. */
    val gaps: List<List<LatLon>>
        get() = segments.zipWithNext { a, b -> listOf(a.last(), b.first()) }.filter { (a, b) -> haversineKm(a, b) > 0.05 }
}

data class TrailData(val trails: List<Trail>, val spots: List<Spot>)

/** The map's colors: green, blue, red and black, like the trail grades used in the UK. */
enum class TrailGrade { EASY, MODERATE, HARD, VERY_HARD }

/**
 * Shenandoah National Park's hiking difficulty (US National Park Service): the square root of
 * climb in feet x 2 x distance in miles. The park has five levels; its two lowest are Easy here.
 */
fun trailGrade(trail: Trail): TrailGrade {
    val rating = sqrt(trail.climbM * FEET_PER_METRE * 2 * trailLengthKm(trail) / KM_PER_MILE)
    return when {
        rating < 100 -> TrailGrade.EASY      // "Easiest" and "Moderate" (fine for novice hikers)
        rating < 150 -> TrailGrade.MODERATE  // "Moderately strenuous"
        rating < 200 -> TrailGrade.HARD      // "Strenuous"
        else -> TrailGrade.VERY_HARD         // "Very strenuous"
    }
}

/** The packing list has three levels, so Very hard starts from the Hard list. */
fun TrailGrade.toDifficulty(): Difficulty = when (this) {
    TrailGrade.EASY -> Difficulty.EASY
    TrailGrade.MODERATE -> Difficulty.MODERATE
    TrailGrade.HARD, TrailGrade.VERY_HARD -> Difficulty.HARD
}

/**
 * Walking time in minutes, start to finish, to the nearest half hour. A common form of Naismith's
 * rule: 15 minutes per km, plus 10 minutes per 100 m of climb. Breaks are not included.
 */
fun walkingMinutes(trail: Trail): Int {
    val minutes = trailLengthKm(trail) * 15 + trail.climbM / 10.0
    return (minutes / 30).roundToInt().coerceAtLeast(1) * 30
}

/** Start to finish. A gap counts as a straight line: the real path there is at least that long. */
fun trailLengthKm(trail: Trail): Double =
    trail.segments.flatten().zipWithNext { a, b -> haversineKm(a, b) }.sum()

/** The point halfway along the trail, where the map puts the hiker. */
fun trailMiddle(trail: Trail): LatLon {
    var left = trailLengthKm(trail) / 2
    for ((a, b) in trail.segments.flatten().zipWithNext()) {
        val step = haversineKm(a, b)
        if (left <= step) {
            val part = left / step // how far between a and b
            return LatLon(a.latitude + (b.latitude - a.latitude) * part, a.longitude + (b.longitude - a.longitude) * part)
        }
        left -= step
    }
    return trail.finish
}

/** Distance over the Earth's surface (haversine formula, mean radius 6371.0088 km). */
fun haversineKm(a: LatLon, b: LatLon): Double {
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_KM * asin(sqrt(h))
}

private const val EARTH_RADIUS_KM = 6371.0088
private const val FEET_PER_METRE = 3.28084
private const val KM_PER_MILE = 1.609344

/** The area that "Plan this hike" fills in: the village at the start, with the start's coordinates. */
fun Trail.toArea(): Area = Area(areaLabel(place, region, "Lebanon"), start.latitude, start.longitude)
