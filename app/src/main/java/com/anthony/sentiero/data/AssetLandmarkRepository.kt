// Data layer: reads the hiking spots from the JSON file bundled with the app (decision 13).
// It gets a function that returns the text instead of a Context, so it runs on the JVM in tests.
// A broken file is a programming bug, so it isn't caught: LandmarkDataTest guards the real one.
package com.anthony.sentiero.data

import com.anthony.sentiero.data.local.LandmarkFileDto
import com.anthony.sentiero.domain.Landmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class AssetLandmarkRepository(private val readJson: () -> String) : LandmarkRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex() // the map and the form may ask at the same time; decode only once
    private var loaded: List<Landmark>? = null

    override suspend fun landmarks(): List<Landmark> = mutex.withLock {
        loaded ?: withContext(Dispatchers.IO) {
            json.decodeFromString<LandmarkFileDto>(readJson()).landmarks.map { it.toLandmark() }
        }.also { loaded = it }
    }

    override suspend fun landmark(id: String): Landmark? = landmarks().find { it.id == id }
}
