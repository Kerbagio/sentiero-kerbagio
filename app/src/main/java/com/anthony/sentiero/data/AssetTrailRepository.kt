// Data layer: reads the hiking trails from the JSON file bundled with the app (decision 13).
// It gets a function that returns the text instead of a Context, so it runs on the JVM in tests.
// A broken file is a programming bug, so it isn't caught: TrailDataTest guards the real one.
package com.anthony.sentiero.data

import com.anthony.sentiero.data.local.TrailFileDto
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class AssetTrailRepository(private val readJson: () -> String) : TrailRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex() // the map and the form may ask at the same time; decode only once
    private var loaded: TrailData? = null

    override suspend fun trailData(): TrailData = mutex.withLock {
        loaded ?: withContext(Dispatchers.IO) {
            json.decodeFromString<TrailFileDto>(readJson()).toTrailData()
        }.also { loaded = it }
    }

    override suspend fun trail(id: String): Trail? = trailData().trails.find { it.id == id }
}
