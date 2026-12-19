// UI layer (state holder): turns the repository's completed hikes into the Completed list's rows
// (the trail journal). It survives rotation, and stateIn(WhileSubscribed(5_000)) stops the query
// 5 s after the screen goes away. It also keeps the search text (2.15) and filters the rows. Text that needs strings.xml stays as data for the screen.
package com.anthony.sentiero.ui.completed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anthony.sentiero.SentieroApp
import com.anthony.sentiero.data.TripRepository
import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.label
import com.anthony.sentiero.domain.matchesQuery
import com.anthony.sentiero.ui.shortDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate

/** "Forgot: Headlamp" when [more] is 0, otherwise "Forgot: Headlamp +2 more". */
data class ForgotTag(val first: String, val more: Int)

data class CompletedRow(
    val id: String,
    val routeName: String,
    val dateLabel: String,  // "Sun 25 Oct · Easy"
    val notes: String?,     // trimmed; null shows "No notes"
    val forgot: ForgotTag?, // null when nothing was forgotten
)

sealed interface CompletedUiState {
    data object Loading : CompletedUiState
    data object Empty : CompletedUiState
    /** [rows] is empty when the search matches nothing; the screen then shows the no-match text. */
    data class Content(val rows: List<CompletedRow>, val showSearch: Boolean) : CompletedUiState
}

class CompletedViewModel(repo: TripRepository, clock: Clock) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    fun onQueryChange(text: String) { _query.value = text.take(MAX_QUERY) }

    // combine runs again when the hikes change or the search text changes. The filter is local, so it is instant.
    val uiState: StateFlow<CompletedUiState> = combine(
        // Below 3 hikes the field hides, so its text is cleared too: a hidden search must not filter.
        repo.observeCompleted().onEach { hikes -> if (hikes.size < SEARCH_FROM) _query.value = "" },
        _query,
    ) { hikes, query ->
        val today = LocalDate.now(clock)
        if (hikes.isEmpty()) {
            CompletedUiState.Empty
        } else {
            CompletedUiState.Content(
                rows = hikes.filter { matchesQuery(it, query) }.map { it.toRow(today) },
                showSearch = hikes.size >= SEARCH_FROM,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompletedUiState.Loading)

    companion object {
        const val SEARCH_FROM = 3 // completed hikes needed before the search field shows
        const val MAX_QUERY = 60

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                CompletedViewModel(app.container.tripRepository, app.container.clock)
            }
        }
    }
}

/** Kept outside the class so the row rules can be tested without a ViewModel. */
fun CompletedSummary.toRow(today: LocalDate) = CompletedRow(
    id = hike.id,
    routeName = hike.routeName,
    dateLabel = "${shortDate(hike.date, today)} · ${hike.difficulty.label}",
    notes = hike.notes.trim().ifEmpty { null },
    forgot = firstForgotten?.let { ForgotTag(it, more = forgottenCount - 1) },
)
