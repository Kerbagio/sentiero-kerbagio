// UI layer (state holder): turns the repository's completed hikes into the Completed list's rows
// (the trail journal). It survives rotation, and stateIn(WhileSubscribed(5_000)) stops the query
// 5 s after the screen goes away. Text that needs strings.xml stays as data for the screen.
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
import com.anthony.sentiero.ui.shortDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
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
    data class Content(val rows: List<CompletedRow>) : CompletedUiState
}

class CompletedViewModel(repo: TripRepository, clock: Clock) : ViewModel() {

    val uiState: StateFlow<CompletedUiState> = repo.observeCompleted()
        .map { hikes ->
            val today = LocalDate.now(clock)
            if (hikes.isEmpty()) CompletedUiState.Empty else CompletedUiState.Content(hikes.map { it.toRow(today) })
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompletedUiState.Loading)

    companion object {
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
