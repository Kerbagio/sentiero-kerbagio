// Data layer: where the hiking trails come from, as the ViewModels see it. An interface, so
// tests can pass a fake list and the bundled file could be replaced without touching a screen.
package com.anthony.sentiero.data

import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.TrailData

interface TrailRepository {
    suspend fun trailData(): TrailData

    /** Null when no trail has this id. */
    suspend fun trail(id: String): Trail?
}
