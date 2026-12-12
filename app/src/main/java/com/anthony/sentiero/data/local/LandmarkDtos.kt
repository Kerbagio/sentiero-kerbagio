// Data layer (local): the JSON shape of the bundled assets/landmarks.json, which
// tools/fetch_trails.py writes. Kept apart from the domain models so the file format (short
// [lat, lon] pairs) can change without touching the screens.
package com.anthony.sentiero.data.local

import com.anthony.sentiero.domain.Landmark
import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.Trail
import kotlinx.serialization.Serializable

@Serializable
data class LandmarkFileDto(val attribution: String, val captured: String, val landmarks: List<LandmarkDto>)

@Serializable
data class LandmarkDto(
    val id: String,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val trails: List<TrailDto>,
) {
    fun toLandmark() = Landmark(id, name, region, latitude, longitude, trails.map { it.toTrail() })
}

/** [segments] is a list of lines, each a list of [latitude, longitude] pairs. */
@Serializable
data class TrailDto(
    val osmId: Long,
    val name: String,
    val ref: String? = null,
    val kmFromSpot: Double,
    val segments: List<List<List<Double>>>,
) {
    fun toTrail() = Trail(osmId, name, ref, kmFromSpot, segments.map { line -> line.map { (lat, lon) -> LatLon(lat, lon) } })
}
