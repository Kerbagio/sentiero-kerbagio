// Data layer: where the hiking spots come from, as the ViewModels see it. An interface, so
// tests can pass a fake list and the bundled file could be replaced without touching a screen.
package com.anthony.sentiero.data

import com.anthony.sentiero.domain.Landmark

interface LandmarkRepository {
    suspend fun landmarks(): List<Landmark>

    /** Null when no spot has this id. */
    suspend fun landmark(id: String): Landmark?
}
