// JVM test that reads the real app/src/main/assets/landmarks.json through the repository.
// Card: protects=the bundled trail data after every run of tools/fetch_trails.py; fails_when=the
// file is missing or malformed, a spot has no trail, a point is outside Lebanon, or the
// OpenStreetMap credit is gone; no_claim=that the trails are complete or up to date
package com.anthony.sentiero.data

import com.anthony.sentiero.data.local.LandmarkFileDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LandmarkDataTest {

    // Gradle runs unit tests from the app module's folder.
    private val file = File("src/main/assets/landmarks.json")
    private val repository = AssetLandmarkRepository { file.readText() }

    @Test
    fun eightToTwelveSpotsWithUniqueIds() = runTest {
        val ids = repository.landmarks().map { it.id }

        assertTrue("${ids.size} spots", ids.size in 8..12)
        assertEquals(ids.size, ids.toSet().size)
        assertEquals("Qadisha Valley", repository.landmark("qadisha-valley")?.name)
    }

    @Test
    fun everySpotHasATrailAndEverySegmentIsALine() = runTest {
        repository.landmarks().forEach { spot ->
            assertTrue("${spot.id} has no trails", spot.trails.isNotEmpty())
            assertEquals("${spot.id}: nearest first", spot.trails.sortedBy { it.kmFromSpot }, spot.trails)
            spot.trails.forEach { trail ->
                assertTrue("${trail.name} has no segments", trail.segments.isNotEmpty())
                assertTrue("${trail.name} has a lone point", trail.segments.all { it.size >= 2 })
            }
        }
    }

    @Test
    fun everyPointIsInsideLebanon() = runTest {
        repository.landmarks().forEach { spot ->
            assertTrue(spot.id, spot.latitude in 33.0..34.75 && spot.longitude in 35.0..36.7)
            spot.trails.flatMap { it.segments.flatten() }.forEach { point ->
                assertTrue("${spot.id}: $point", point.latitude in 33.0..34.75 && point.longitude in 35.0..36.7)
            }
        }
    }

    @Test
    fun theAttributionIsPresent() {
        val attribution = Json.decodeFromString<LandmarkFileDto>(file.readText()).attribution

        assertTrue(attribution, "© OpenStreetMap contributors" in attribution)
    }
}
