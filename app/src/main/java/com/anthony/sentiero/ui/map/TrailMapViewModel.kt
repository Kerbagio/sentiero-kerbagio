// UI layer (state holder): which trail is open on the Map tab, and whether the map background
// could load. The open trail lives in SavedStateHandle, so it survives rotation and even Android
// closing the app in the background. It knows nothing about MapLibre.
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
import com.anthony.sentiero.data.TrailRepository
import com.anthony.sentiero.domain.Spot
import com.anthony.sentiero.domain.Trail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** The map background comes from the internet; the trails don't. */
enum class MapTiles { Loading, Ready, Failed }

data class TrailMapUiState(
    val trails: List<Trail> = emptyList(),
    val spots: List<Spot> = emptyList(),
    val selected: Trail? = null, // null shows all the trails
    val tiles: MapTiles = MapTiles.Loading,
)

class TrailMapViewModel(repo: TrailRepository, private val saved: SavedStateHandle) : ViewModel() {

    private val tiles = MutableStateFlow(MapTiles.Loading)

    val uiState: StateFlow<TrailMapUiState> = combine(
        flow { emit(repo.trailData()) },
        saved.getStateFlow<String?>(SELECTED, null),
        tiles,
    ) { map, selectedId, tiles ->
        TrailMapUiState(map.trails, map.spots, map.trails.find { it.id == selectedId }, tiles)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TrailMapUiState())

    /** A tap on a hiker, on a trail's line or on a row all land here. */
    fun select(id: String) { saved[SELECTED] = id }
    fun dismiss() { saved[SELECTED] = null }

    fun tilesLoaded() { tiles.value = MapTiles.Ready }
    fun tilesFailed() { tiles.value = MapTiles.Failed }

    /** The screen removes the map view while Failed, so going back to Loading builds a new one. */
    fun retryTiles() { tiles.value = MapTiles.Loading }

    companion object {
        private const val SELECTED = "selectedTrail"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                TrailMapViewModel(app.container.trailRepository, createSavedStateHandle())
            }
        }
    }
}
