// UI layer (state holder): keeps what the user typed in the New hike form. Because it
// lives in a ViewModel, the name, date, difficulty and area search survive rotation. It decides
// when Save is allowed and asks the repository to create the hike, from a starting list (2.29) or
// from the last completed hike's list (2.9, rule 3). Opened from the map, it starts with that trail filled in (2.18).
// With an editId it is the Edit hike form (2.14): it loads that hike once and saves its details, never its list.
package com.anthony.sentiero.ui.form

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anthony.sentiero.SentieroApp
import com.anthony.sentiero.data.TrailRepository
import com.anthony.sentiero.data.TripRepository
import com.anthony.sentiero.data.WeatherRepository
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.ListSource
import com.anthony.sentiero.domain.StartingList
import com.anthony.sentiero.domain.toArea
import com.anthony.sentiero.domain.toDifficulty
import com.anthony.sentiero.domain.trailGrade
import com.anthony.sentiero.ui.components.AreaSearchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The "Last hike" chip: the newest completed hike (rule 3). */
data class LastHikeOption(val id: String, val routeName: String, val totalCount: Int)

/** What Save hands to navigation: the new hike, and how its list started (2.9). */
data class SavedHike(val id: String, val fromLastHike: Boolean, val fellBackToBasics: Boolean)

data class HikeFormUiState(
    val routeName: String = "",
    val date: LocalDate? = null,
    val difficulty: Difficulty? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false, // true until the "Couldn't save" snackbar has been shown
    val lastHike: LastHikeOption? = null, // null: no completed hike, so its chip doesn't show (rule 12)
    val pickedLastHike: Boolean? = null,  // the user's tap; null until they choose
    val startingList: StartingList = StartingList.DAY_HIKE, // used when not starting from the last hike (2.29)
    val isEditing: Boolean = false,       // 2.14: "Edit hike" title, "Save changes", no list chips
    val editTargetGone: Boolean = false,  // 2.14: the hike was deleted, so the screen goes back
) {
    val canSave: Boolean
        get() = routeName.isNotBlank() && date != null && difficulty != null && !isSaving

    /** Exactly one chip is selected; "Last hike" is preselected when it exists (CEO-6). */
    val startsFromLastHike: Boolean
        get() = lastHike != null && (pickedLastHike ?: true)
}

class HikeFormViewModel(
    private val repo: TripRepository,
    weather: WeatherRepository,
    trails: TrailRepository,
    trailId: String? = null, // set by the map's "Plan this hike"
    private val editId: String? = null, // set by "Edit hike" (2.14)
) : ViewModel() {

    private val _uiState = MutableStateFlow(HikeFormUiState(isEditing = editId != null))
    val uiState: StateFlow<HikeFormUiState> = _uiState.asStateFlow()

    fun onRouteNameChange(value: String) = _uiState.update { it.copy(routeName = value.take(MAX_ROUTE_NAME)) }
    fun onDatePicked(value: LocalDate) = _uiState.update { it.copy(date = value) }
    fun onDifficultyPicked(value: Difficulty) = _uiState.update { it.copy(difficulty = value) }
    fun onLastHikePicked() = _uiState.update { it.copy(pickedLastHike = true) }
    fun onStartingListPicked(list: StartingList) = _uiState.update { it.copy(pickedLastHike = false, startingList = list) }

    init {
        viewModelScope.launch {
            repo.observeCompleted().map { it.firstOrNull() }.collect { newest ->
                // If the last hike is deleted while the form is open, keep its chip: Save then
                // reports "Last hike was deleted; started from basics." instead of switching silently (T6).
                if (newest != null) {
                    _uiState.update {
                        it.copy(lastHike = LastHikeOption(newest.hike.id, newest.hike.routeName, newest.totalCount))
                    }
                }
            }
        }
    }

    /** The area search. viewModelScope cancels a running search when the form closes (rule 17). */
    val areaSearch = AreaSearchState(weather, viewModelScope)

    // Below areaSearch on purpose: init blocks run in file order, and this one uses it.
    init {
        if (trailId != null) viewModelScope.launch {
            trails.trail(trailId)?.let { trail -> // an unknown id leaves the form blank
                onRouteNameChange(trail.title)
                onDifficultyPicked(trailGrade(trail).toDifficulty())
                areaSearch.pick(trail.toArea())
            }
        }
        // 2.14: read the hike once. Later changes in Room don't overwrite what the user is typing.
        if (editId != null) viewModelScope.launch {
            val hike = repo.observeHike(editId).first()
            if (hike == null) {
                _uiState.update { it.copy(editTargetGone = true) }
                return@launch
            }
            _uiState.update { it.copy(routeName = hike.routeName, date = hike.date, difficulty = hike.difficulty) }
            hike.area?.let { areaSearch.pick(it) } // kept as it is unless cleared or picked again (R3-2)
        }
    }

    /** Creates the hike, then calls [onSaved] so the screen can open it. */
    fun save(onSaved: (SavedHike) -> Unit) {
        val s = _uiState.value
        if (!s.canSave) return // a second tap arrives here with isSaving = true and stops
        _uiState.update { it.copy(isSaving = true) } // set before the save starts, not inside it
        viewModelScope.launch {
            try {
                if (editId != null) {
                    // Only the details change; the list stays exactly as it was (answer 3).
                    repo.updateHike(editId, s.routeName, s.date!!, s.difficulty!!, areaSearch.pickedArea)
                    onSaved(SavedHike(editId, fromLastHike = false, fellBackToBasics = false))
                    return@launch
                }
                // Save never waits on the network: only an already picked area is saved.
                val source = s.lastHike?.takeIf { s.startsFromLastHike }
                    ?.let { ListSource.LastHike(it.id) } ?: ListSource.Template(s.startingList)
                val result = repo.createHike(s.routeName, s.date!!, s.difficulty!!, area = areaSearch.pickedArea, source = source)
                onSaved(
                    SavedHike(
                        id = result.id,
                        fromLastHike = source is ListSource.LastHike && !result.fellBackToTemplate,
                        fellBackToBasics = result.fellBackToTemplate,
                    )
                )
            } catch (e: SQLiteException) {
                // Only database errors: keep everything typed and let the user try again.
                _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** The screen calls this once the "Couldn't save" snackbar has been shown. */
    fun onSaveErrorShown() = _uiState.update { it.copy(saveFailed = false) }

    companion object {
        const val MAX_ROUTE_NAME = 80
        const val SHOW_COUNTER_FROM = 64 // the counter appears only near the limit (DR-6A)

        fun factory(trailId: String?, editId: String? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                HikeFormViewModel(
                    app.container.tripRepository, app.container.weatherRepository, app.container.trailRepository, trailId, editId,
                )
            }
        }
    }
}
