// Test fake: a short fixed list of hiking spots instead of the bundled JSON file, so ViewModel
// tests don't depend on which trails were captured.
package com.anthony.sentiero.fakes

import com.anthony.sentiero.data.LandmarkRepository
import com.anthony.sentiero.domain.Landmark
import com.anthony.sentiero.domain.LatLon
import com.anthony.sentiero.domain.Trail

class FakeLandmarkRepository(private val spots: List<Landmark> = listOf(qadisha, chouf)) : LandmarkRepository {
    override suspend fun landmarks(): List<Landmark> = spots
    override suspend fun landmark(id: String): Landmark? = spots.find { it.id == id }

    companion object {
        private fun trail(osmId: Long, ref: String) =
            Trail(osmId, "Lebanon Mountain Trail", ref, 0.5, listOf(listOf(LatLon(34.24, 35.9), LatLon(34.25, 35.95))))

        val qadisha = Landmark(
            "qadisha-valley", "Qadisha Valley", "North Lebanon", 34.28182, 35.95475, listOf(trail(5, "LMT 5"), trail(6, "LMT 6")),
        )
        val chouf = Landmark("chouf-cedars", "Chouf Cedars", "Mount Lebanon", 33.66207, 35.70052, listOf(trail(17, "LMT 17")))
    }
}
