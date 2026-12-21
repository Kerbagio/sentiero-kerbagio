// UI layer (state holder): joins one hike and its packing items into the detail screen's
// state. Ticks, adds and deletes go straight to the repository; Room then re-emits the
// items, so the screen always shows what is really saved. It also runs the forecast panel:
// rule 18 decides locally, and only a new (area, date) fetches, so ticks and rotation never refetch.
// The suggestion chips (rule 19) are the loaded forecast checked against the current item labels.
// The °C | °F choice is read from and saved to UnitsPreference, so every hike shows the same units.
// An upcoming hike also looks for the same route in the journal (rule 14) to show "You hiked this on…".
// The reminder row (2.16) joins the hike, the clock and whether Android allows our notifications.
package com.anthony.sentiero.ui.detail

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anthony.sentiero.SentieroApp
import com.anthony.sentiero.data.TripRepository
import com.anthony.sentiero.data.UnitsPreference
import com.anthony.sentiero.data.WeatherRepository
import com.anthony.sentiero.domain.DailyForecast
import com.anthony.sentiero.domain.ForecastCard
import com.anthony.sentiero.domain.ForecastResult
import com.anthony.sentiero.domain.Hike
import com.anthony.sentiero.domain.PackingItem
import com.anthony.sentiero.domain.Place
import com.anthony.sentiero.domain.ReminderRow
import com.anthony.sentiero.domain.Units
import com.anthony.sentiero.domain.WeatherFailure
import com.anthony.sentiero.domain.forecastCard
import com.anthony.sentiero.domain.label
import com.anthony.sentiero.domain.noteExcerpt
import com.anthony.sentiero.domain.reminderAt
import com.anthony.sentiero.domain.reminderRow
import com.anthony.sentiero.domain.sameRouteMatch
import com.anthony.sentiero.domain.suggest
import com.anthony.sentiero.ui.components.AreaSearchState
import com.anthony.sentiero.ui.shortDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZonedDateTime

sealed interface HikeDetailUiState {
    data object Loading : HikeDetailUiState
    data object NotFound : HikeDetailUiState // missing when opened
    data object Deleted : HikeDetailUiState  // deleted from this screen: just leave, no message
    data class Content(
        val title: String,
        val subtitle: String,     // "Sat 14 Nov · Moderate"
        val journal: Boolean,     // completed: read-only journal mode (2.5)
        val notes: String?,       // the journal's notes, trimmed; null when blank
        val canMarkDone: Boolean, // upcoming and dated today or earlier (rule 4): the pinned button
        val packed: Int,
        val total: Int,
        val items: List<PackingItem>,
        val area: String? = null, // the picked place's label, for Share hike (2.19)
        val sameRoute: SameRouteNote? = null, // upcoming only: the same route in the journal (2.11)
    ) : HikeDetailUiState
}

/** "You hiked this on <dateLabel>." or, with notes, 'You hiked this on <dateLabel>: "<excerpt>"'. */
data class SameRouteNote(val hikeId: String, val dateLabel: String, val excerpt: String?)

/** What the forecast panel shows. Hidden = no panel at all (past or completed hike). */
sealed interface ForecastPanelUi {
    data object Hidden : ForecastPanelUi
    data object NoArea : ForecastPanelUi
    data class TooFar(val from: LocalDate) : ForecastPanelUi
    data class Loading(val place: String) : ForecastPanelUi
    data class Content(val place: String, val date: LocalDate, val daily: DailyForecast) : ForecastPanelUi
    data class Error(val noRow: Boolean, val offline: Boolean) : ForecastPanelUi
}

/** One-time messages for the screen's snackbar. */
sealed interface HikeDetailEvent {
    data class Deleted(val item: PackingItem) : HikeDetailEvent // "<label> deleted." + Undo
    data object SaveFailed : HikeDetailEvent                     // "Couldn't save. Try again."
    data object MovedBack : HikeDetailEvent                      // 2.12: "Moved back to Upcoming."
}

class HikeDetailViewModel(
    val hikeId: String,
    private val repo: TripRepository,
    private val weather: WeatherRepository,
    private val clock: Clock,
    private val unitsPreference: UnitsPreference,
) : ViewModel() {

    // Set once deleteHike succeeds, so the hike's disappearance reads as Deleted, not NotFound.
    private val deleted = MutableStateFlow(false)

    val uiState: StateFlow<HikeDetailUiState> =
        combine(repo.observeHike(hikeId), repo.observeItems(hikeId), deleted, repo.observeCompleted()) { hike, items, wasDeleted, completed ->
            if (hike == null) {
                if (wasDeleted) HikeDetailUiState.Deleted else HikeDetailUiState.NotFound
            } else {
                HikeDetailUiState.Content(
                    title = hike.routeName,
                    subtitle = "${shortDate(hike.date, LocalDate.now(clock))} · ${hike.difficulty.label}",
                    journal = hike.completedAt != null,
                    notes = hike.notes.trim().ifEmpty { null },
                    canMarkDone = hike.completedAt == null && !hike.date.isAfter(LocalDate.now(clock)),
                    packed = items.count { it.isPacked },
                    total = items.size,
                    items = items,
                    area = hike.area?.label,
                    // Rule 14 in upcoming mode only; a journal entry doesn't point to another one.
                    sameRoute = if (hike.completedAt != null) null else sameRouteMatch(hike, completed)?.let { match ->
                        SameRouteNote(match.id, shortDate(match.date, LocalDate.now(clock)), noteExcerpt(match.notes))
                    },
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HikeDetailUiState.Loading)

    private val _forecast = MutableStateFlow<ForecastPanelUi>(ForecastPanelUi.Hidden)
    val forecast: StateFlow<ForecastPanelUi> = _forecast.asStateFlow()

    /** Rule 19: recomputed when the forecast loads and whenever the items change; empty otherwise. */
    val suggestions: StateFlow<List<String>> =
        combine(_forecast, repo.observeItems(hikeId)) { panel, items ->
            if (panel is ForecastPanelUi.Content) suggest(panel.daily, items.map { it.label }) else emptyList()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** °C + km/h or °F + mph; only the display changes, the chips stay on metric values. */
    val units: StateFlow<Units> = unitsPreference.units
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Units.METRIC)

    fun onUnitsChange(units: Units) {
        viewModelScope.launch {
            try {
                unitsPreference.set(units) // DataStore writes are suspend
            } catch (e: IOException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    // Only the screen can ask Android these, so it reports them here (2.16).
    private val notificationsEnabled = MutableStateFlow(true)
    private val deniedThisVisit = MutableStateFlow(false)
    private val checkedAt = MutableStateFlow(ZonedDateTime.now(clock)) // "now" for the 18:00 cut-off

    /** The reminder row; null for a completed or missing hike, which has no row. */
    val reminder: StateFlow<ReminderRow?> =
        combine(repo.observeHike(hikeId), notificationsEnabled, deniedThisVisit, checkedAt) { hike, enabled, denied, now ->
            if (hike == null || hike.completedAt != null) null
            else reminderRow(hike.reminderOn, reminderAt(hike.date, now), enabled, denied)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Every time the screen comes back, e.g. from Android's settings: notifications and the time may have changed. */
    fun onNotificationsChecked(enabled: Boolean) {
        notificationsEnabled.value = enabled
        checkedAt.value = ZonedDateTime.now(clock)
    }

    fun onNotificationsDenied() { deniedThisVisit.value = true }

    fun onReminderToggle(on: Boolean) {
        viewModelScope.launch {
            try {
                // false: 18:00 passed while the screen was open, so refresh the row to "Too late".
                if (!repo.setReminder(hikeId, on)) checkedAt.value = ZonedDateTime.now(clock)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    private var forecastJob: Job? = null
    private var forecastKey: ForecastCard.Request? = null // the last (area, date) fetched

    /** The search inside the Add-area sheet; its own state, separate from the form's. */
    val addAreaSearch = AreaSearchState(weather, viewModelScope)

    init {
        // Recompute the panel whenever the hike changes (e.g. Add area). Items are another
        // table, so ticking never re-emits here.
        viewModelScope.launch {
            repo.observeHike(hikeId).collect { hike -> onHike(hike) }
        }
    }

    private fun onHike(hike: Hike?) {
        val card = if (hike == null) ForecastCard.Hidden else forecastCard(hike, LocalDate.now(clock))
        when (card) {
            ForecastCard.Hidden -> stopForecast(ForecastPanelUi.Hidden)
            ForecastCard.NoArea -> stopForecast(ForecastPanelUi.NoArea)
            is ForecastCard.TooFar -> stopForecast(ForecastPanelUi.TooFar(card.availableFrom))
            is ForecastCard.Request -> if (card != forecastKey) {
                forecastKey = card
                fetchForecast(card)
            }
        }
    }

    private fun stopForecast(panel: ForecastPanelUi) {
        forecastJob?.cancel()
        forecastKey = null
        _forecast.value = panel
    }

    private fun fetchForecast(request: ForecastCard.Request) {
        forecastJob?.cancel()
        _forecast.value = ForecastPanelUi.Loading(request.area.label)
        forecastJob = viewModelScope.launch {
            _forecast.value = when (val result = weather.dailyForecast(request.area, request.date)) {
                is ForecastResult.Day -> ForecastPanelUi.Content(request.area.label, request.date, result.forecast)
                ForecastResult.NoRowForDate -> ForecastPanelUi.Error(noRow = true, offline = false)
                is ForecastResult.Failed ->
                    ForecastPanelUi.Error(noRow = false, offline = result.failure == WeatherFailure.OFFLINE)
            }
        }
    }

    /** Retry works only from Error; a tap while Loading is ignored. */
    fun retryForecast() {
        val key = forecastKey ?: return
        if (_forecast.value is ForecastPanelUi.Error) fetchForecast(key)
    }

    /** A place tapped in the Add-area sheet. Room re-emits the hike, and the panel fetches. */
    fun onAreaPicked(place: Place) {
        addAreaSearch.clear()
        viewModelScope.launch {
            try {
                repo.setArea(hikeId, place.toArea())
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    /** Delete, after the dialog. The screen leaves when the state turns Deleted. */
    fun deleteHike() {
        viewModelScope.launch {
            try {
                deleted.value = true // first, so the hike vanishing is read as Deleted
                repo.deleteHike(hikeId)
            } catch (e: SQLiteException) {
                deleted.value = false
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    /** Undo on "Moved to Completed.": back to Upcoming, journal kept (rule 5). */
    fun reopen() {
        viewModelScope.launch {
            try {
                repo.reopenHike(hikeId)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    /** 2.12, from the journal's ⋮ menu: notes and Forgot flags stay; Room re-emits and the screen turns back into upcoming mode. */
    fun moveBack() {
        viewModelScope.launch {
            try {
                repo.reopenHike(hikeId)
                _events.send(HikeDetailEvent.MovedBack)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    /** [checked] is the checkbox's new value: we save it as-is, never "flip what we had". */
    fun onTick(itemId: String, checked: Boolean) {
        viewModelScope.launch {
            try {
                repo.setPacked(itemId, checked)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed) // the checkbox keeps showing what is saved
            }
        }
    }

    // The "+ Add item" text lives here so it survives rotation and stays if a save fails.
    private val _addText = MutableStateFlow("")
    val addText: StateFlow<String> = _addText.asStateFlow()

    // A Channel delivers each event once, even if the screen is recreated in between.
    private val _events = Channel<HikeDetailEvent>(Channel.BUFFERED)
    val events: Flow<HikeDetailEvent> = _events.receiveAsFlow()

    fun onAddTextChange(value: String) {
        _addText.value = value.take(MAX_ITEM_LABEL)
    }

    /** Adds the typed item at the end; clears the field only if something was added. */
    fun onAddSubmit() {
        val text = _addText.value
        viewModelScope.launch {
            try {
                if (repo.addItem(hikeId, text)) _addText.value = ""
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed) // the typed text stays
            }
        }
    }

    /** A chip tap appends the item unpacked; once it is on the list, its own chip disappears. */
    fun onSuggestionTap(item: String) {
        viewModelScope.launch {
            try {
                repo.addItem(hikeId, item)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    fun onDelete(itemId: String) {
        viewModelScope.launch {
            try {
                val removed = repo.deleteItem(itemId) ?: return@launch // already gone
                _events.send(HikeDetailEvent.Deleted(removed))
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    fun onUndoDelete(item: PackingItem) {
        viewModelScope.launch {
            try {
                repo.restoreItem(hikeId, item)
            } catch (e: SQLiteException) {
                _events.send(HikeDetailEvent.SaveFailed)
            }
        }
    }

    companion object {
        const val MAX_ITEM_LABEL = 60
        const val SHOW_COUNTER_FROM = 48 // the counter appears only near the limit (DR-6A)

        fun factory(hikeId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                HikeDetailViewModel(
                    hikeId,
                    app.container.tripRepository,
                    app.container.weatherRepository,
                    app.container.clock,
                    app.container.unitsPreference,
                )
            }
        }
    }
}
