// Domain layer (pure rules): the hiking spots on the Map tab and their trails (decision 13).
// It is plain Kotlin with no Android or MapLibre imports, so lengths and titles are tested on
// the JVM, and the map view is only one way to draw them.
package com.anthony.sentiero.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val latitude: Double, val longitude: Double)

/**
 * One marked trail. [kmFromSpot] is how far its closest point is from the spot. OpenStreetMap can
 * have gaps in a trail, so it is a list of [segments].
 */
data class Trail(
    val osmId: Long,
    val name: String,
    val ref: String?,
    val kmFromSpot: Double,
    val segments: List<List<LatLon>>,
)

data class Landmark(
    val id: String,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val trails: List<Trail>, // nearest first, never empty
)

/** "LMT 6 · Lebanon Mountain Trail", or just the name when there is no ref (or it repeats the name). */
fun trailTitle(trail: Trail): String = listOfNotNull(trail.ref, trail.name).distinct().joinToString(" · ")

/** The drawn length. Each segment is summed on its own, so the gaps between them don't count. */
fun trailLengthKm(trail: Trail): Double =
    trail.segments.sumOf { segment -> segment.zipWithNext { a, b -> haversineKm(a, b) }.sum() }

/**
 * A rough walking time in minutes: one way at 3 km/h (a slow mountain pace), to the nearest half
 * hour. It knows nothing about climbs or breaks, so the screen says "about".
 */
fun walkingMinutes(trail: Trail): Int = (trailLengthKm(trail) / WALKING_KMH * 2).roundToInt().coerceAtLeast(1) * 30

private const val WALKING_KMH = 3.0

/** Distance over the Earth's surface (haversine formula, mean radius 6371.0088 km). */
fun haversineKm(a: LatLon, b: LatLon): Double {
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2).pow(2)
    return 2 * EARTH_RADIUS_KM * asin(sqrt(h))
}

private const val EARTH_RADIUS_KM = 6371.0088

/** The area that "Plan a hike here" fills in, labelled like a picked search result. */
fun Landmark.toArea(): Area = Area(areaLabel(name, region, "Lebanon"), latitude, longitude)
