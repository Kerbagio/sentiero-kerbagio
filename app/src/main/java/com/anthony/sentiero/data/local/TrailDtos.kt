// Data layer (local): the JSON shape of the bundled assets/trails.json, which
// tools/fetch_trails.py writes. Kept apart from the domain models so the file format (short
// [lat, lon] pairs) can change without touching the screens.
package com.anthony.sentiero.data.local

import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.Spot
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailData
import kotlinx.serialization.Serializable

@Serializable
data class TrailFileDto(val attribution: String, val captured: String, val spots: List<SpotDto>, val trails: List<TrailDto>) {
    fun toTrailData() = TrailData(trails.map { it.toTrail() }, spots.map { Spot(it.name, LatLon(it.latitude, it.longitude)) })
}

@Serializable
data class SpotDto(val name: String, val latitude: Double, val longitude: Double)

/** [segments] is a list of lines, each a list of [latitude, longitude] pairs. */
@Serializable
data class TrailDto(
    val id: String,
    val ref: String? = null,
    val title: String,
    val place: String,
    val region: String,
    val climbM: Int,
    val descentM: Int,
    val near: List<String>,
    val segments: List<List<List<Double>>>,
    val warning: Boolean = false,
) {
    fun toTrail() = Trail(
        id, ref, title, place, region, climbM, descentM, near,
        segments.map { line -> line.map { (lat, lon) -> LatLon(lat, lon) } },
        warning,
    )
}
