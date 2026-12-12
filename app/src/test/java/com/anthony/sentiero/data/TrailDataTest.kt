// JVM test that reads the real app/src/main/assets/trails.json through the repository.
// Card: protects=the bundled trail data after every run of tools/fetch_trails.py; fails_when=the
// file is missing or malformed, a trail is empty or repeated, a point is outside Lebanon, or the
// OpenStreetMap credit is gone; no_claim=that the trails are complete or up to date
package com.anthony.sentiero.data

import com.anthony.sentiero.data.local.TrailFileDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TrailDataTest {

    // Gradle runs unit tests from the app module's folder.
    private val file = File("src/main/assets/trails.json")
    private val repository = AssetTrailRepository { file.readText() }

    @Test
    fun everyTrailAndSpotIsThereOnce() = runTest {
        val data = repository.trailData()

        assertEquals(32, data.trails.map { it.id }.toSet().size)
        assertEquals(32, data.trails.map { it.title }.toSet().size)
        assertEquals(5, data.trails.count { it.warning }) // Maasser to Rashaya
        assertEquals(10, data.spots.map { it.name }.toSet().size)
        assertEquals("Ehden to Qannoubine", repository.trail("4638358")?.title)
    }

    @Test
    fun everyTrailIsALineWithAPossibleClimb() = runTest {
        repository.trailData().trails.forEach { trail ->
            assertTrue("${trail.title} has no segments", trail.segments.isNotEmpty())
            assertTrue("${trail.title} has a lone point", trail.segments.all { it.size >= 2 })
            assertTrue("${trail.title} climbs ${trail.climbM} m", trail.climbM in 0..2500)
        }
    }

    @Test
    fun everyPointIsInsideLebanon() = runTest {
        val data = repository.trailData()
        val points = data.trails.flatMap { it.segments.flatten() } + data.spots.map { it.position }

        points.forEach { assertTrue("$it", it.latitude in 33.0..34.75 && it.longitude in 35.0..36.7) }
    }

    @Test
    fun theAttributionIsPresent() {
        val attribution = Json.decodeFromString<TrailFileDto>(file.readText()).attribution

        assertTrue(attribution, "© OpenStreetMap contributors" in attribution)
    }
}
