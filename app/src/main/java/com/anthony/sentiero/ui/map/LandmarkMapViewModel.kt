// UI layer (state holder): which spot and trail are selected on the Map tab, and whether the map
// itself could load. The selection lives in SavedStateHandle, so it survives rotation and even
// Android closing the app in the background. It knows nothing about MapLibre.
package com.anthony.sentiero.ui.map

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anthony.sentiero.SentieroApp
import com.anthony.sentiero.data.LandmarkRepository
import com.anthony.sentiero.domain.Landmark
import com.anthony.sentiero.domain.Trail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** The map background comes from the internet; the spots and trails don't. */
enum class MapTiles { Loading, Ready, Failed }

data class LandmarkMapUiState(
    val landmarks: List<Landmark> = emptyList(),
    val selectedId: String? = null,
    val selectedTrailId: Long? = null,
    val tiles: MapTiles = MapTiles.Loading,
) {
    /** The spot whose trails are shown; null shows the list of spots. */
    val selected: Landmark? get() = landmarks.find { it.id == selectedId }

    /** The one trail drawn on the map: the picked one, or the spot's nearest until one is picked. */
    val selectedTrail: Trail? get() = selected?.trails?.let { all -> all.find { it.osmId == selectedTrailId } ?: all.firstOrNull() }
}

class LandmarkMapViewModel(repo: LandmarkRepository, private val saved: SavedStateHandle) : ViewModel() {

    private val tiles = MutableStateFlow(MapTiles.Loading)

    val uiState: StateFlow<LandmarkMapUiState> = combine(
        flow { emit(repo.landmarks()) },
        saved.getStateFlow<String?>(SPOT, null),
        saved.getStateFlow<Long?>(TRAIL, null),
        tiles,
        ::LandmarkMapUiState,
    ).stateIn(viewModelScope, SharingStarted.Eagerly, LandmarkMapUiState())

    /** A marker tap and a row tap both land here. */
    fun select(id: String) {
        saved[TRAIL] = null // a trail belongs to the spot it was picked from
        saved[SPOT] = id
    }

    fun selectTrail(osmId: Long) {
        saved[TRAIL] = osmId
    }

    fun dismiss() {
        saved[TRAIL] = null
        saved[SPOT] = null
    }

    fun tilesLoaded() { tiles.value = MapTiles.Ready }
    fun tilesFailed() { tiles.value = MapTiles.Failed }

    /** The screen removes the map view while Failed, so going back to Loading builds a new one. */
    fun retryTiles() { tiles.value = MapTiles.Loading }

    companion object {
        private const val SPOT = "selectedId"
        private const val TRAIL = "selectedTrailId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                LandmarkMapViewModel(app.container.landmarkRepository, createSavedStateHandle())
            }
        }
    }
}
