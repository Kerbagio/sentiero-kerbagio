// Test fake: two made-up trails instead of the bundled JSON file, so ViewModel tests don't depend
// on which trails were captured.
package com.anthony.sentiero.fakes

import com.anthony.sentiero.data.TrailRepository
import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailData

class FakeTrailRepository(private val trails: List<Trail> = listOf(ehden, barouk)) : TrailRepository {
    override suspend fun trailData() = TrailData(trails, spots = emptyList())
    override suspend fun trail(id: String): Trail? = trails.find { it.id == id }

    companion object {
        // About 8.9 km with 400 m of climb: Moderate.
        val ehden = Trail(
            "6", "LMT 6", "Ehden to Qannoubine", "Ehden", "North Lebanon", climbM = 400, descentM = 800,
            near = listOf("Qadisha Valley"), segments = listOf(listOf(LatLon(34.29, 35.96), LatLon(34.21, 35.96))),
        )
        val barouk = Trail(
            "19", "LMT 19", "Barouk to Maasser", "Barouk", "Mount Lebanon", climbM = 300, descentM = 500,
            near = emptyList(), segments = listOf(listOf(LatLon(33.70, 35.69), LatLon(33.66, 35.69))),
        )
    }
}
