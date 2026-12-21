// UI layer (state holder): the Mark-as-done sheet's draft (notes, "forgot" ticks, added rows). It lives in
// the host screen's back-stack entry, so the draft survives rotation; it compares the draft with
// what was loaded (hasChanges, for the discard dialog) and saves it in one repository call.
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
import com.anthony.sentiero.domain.JournalDraft
import com.anthony.sentiero.domain.NewItem
import com.anthony.sentiero.ui.detail.HikeDetailViewModel.Companion.MAX_ITEM_LABEL
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * One row under "Anything you forgot?". isNew = typed in this sheet, not saved yet. removable = it
 * shows ✕: only new rows and rows added after an earlier hike, never the list's own items (ENG-R10).
 */
data class SheetRow(val id: String, val label: String, val forgotten: Boolean, val removable: Boolean, val isNew: Boolean)

data class MarkDoneUi(
    val loaded: Boolean = false,
    val notes: String = "",
    val rows: List<SheetRow> = emptyList(),
    val addText: String = "",          // the "+ Add something you forgot" field
    val removedIds: Set<String> = emptySet(), // saved added-after-hike rows removed with ✕
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,  // shows "Couldn't save. Try again." above the button
    val hasChanges: Boolean = false,  // true → closing asks "Discard your notes?"
)

sealed interface MarkDoneEvent {
    data class Saved(val markDone: Boolean) : MarkDoneEvent
}

class MarkDoneViewModel(
    private val hikeId: String,
    private val repo: TripRepository,
) : ViewModel() {

    private val _ui = MutableStateFlow(MarkDoneUi())
    val ui: StateFlow<MarkDoneUi> = _ui.asStateFlow()

    private val _events = Channel<MarkDoneEvent>(Channel.BUFFERED)
    val events: Flow<MarkDoneEvent> = _events.receiveAsFlow()

    // What was saved when the sheet opened; hasChanges compares the draft with it.
    private var savedNotes = ""
    private var savedForgotten = emptySet<String>()
    private var loadJob: Job? = null

    /** Called when the sheet opens. Loads from Room only once, so a rotation keeps the draft. */
    fun start() {
        if (_ui.value.loaded || loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            val source = repo.journalSource(hikeId) ?: return@launch // hike deleted meanwhile
            savedNotes = source.notes
            savedForgotten = source.items.filter { it.forgotten }.map { it.id }.toSet()
            _ui.value = MarkDoneUi(
                loaded = true,
                notes = source.notes,
                rows = source.items.map { SheetRow(it.id, it.label, it.forgotten, removable = it.addedAfterHike, isNew = false) },
            )
        }
    }

    /** Called when the sheet closes, so the next open starts again from the saved data (rule 5). */
    fun reset() {
        loadJob?.cancel()
        _ui.value = MarkDoneUi()
    }

    fun onNotesChange(text: String) = edit { it.copy(notes = text.take(MAX_NOTES)) }

    fun onToggleForgot(id: String) = edit { ui ->
        ui.copy(rows = ui.rows.map { if (it.id == id) it.copy(forgotten = !it.forgotten) else it })
    }

    /** Saves the draft; a second tap while saving does nothing (one completion, one snackbar). */
    fun save(markDone: Boolean) {
        if (!_ui.value.loaded || _ui.value.isSaving) return
        onAddForgotten() // text still in the add field counts, even without Done on the keyboard
        val ui = _ui.value
        _ui.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                repo.saveJournal(hikeId, ui.toDraft(), markDone)
                _events.send(MarkDoneEvent.Saved(markDone))
            } catch (e: SQLiteException) {
                // T2: nothing was written (one transaction); keep the draft so the user can retry.
                _ui.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    fun onAddTextChange(text: String) = edit { it.copy(addText = text.take(MAX_ITEM_LABEL)) }

    /**
     * "+ Add something you forgot". A label already on the list (trimmed, any case, as in rule 19)
     * ticks that row instead of adding a copy (ENG-R9); otherwise a new ticked row goes at the end.
     */
    fun onAddForgotten() = edit { ui ->
        val label = ui.addText.trim()
        if (label.isEmpty()) return@edit ui.copy(addText = "")
        val match = ui.rows.firstOrNull { it.label.trim().equals(label, ignoreCase = true) }
        val rows = if (match != null) {
            ui.rows.map { if (it.id == match.id) it.copy(forgotten = true) else it }
        } else {
            ui.rows + SheetRow(UUID.randomUUID().toString(), label, forgotten = true, removable = true, isNew = true)
        }
        ui.copy(rows = rows, addText = "")
    }

    /** ✕ on a row: a new row just leaves the draft; a saved one is deleted on Save. */
    fun onRemoveRow(id: String) = edit { ui ->
        val row = ui.rows.firstOrNull { it.id == id && it.removable } ?: return@edit ui
        ui.copy(
            rows = ui.rows - row,
            removedIds = if (row.isNew) ui.removedIds else ui.removedIds + row.id,
        )
    }

    private fun edit(change: (MarkDoneUi) -> MarkDoneUi) = _ui.update { old ->
        val new = change(old)
        new.copy(
            hasChanges = new.notes != savedNotes ||
                new.forgottenIds() != savedForgotten ||
                new.removedIds.isNotEmpty() ||
                new.rows.any { it.isNew } ||
                new.addText.isNotBlank(),
        )
    }

    // Ticks on saved rows only: new rows carry their own tick in NewItem.
    private fun MarkDoneUi.forgottenIds() = rows.filter { it.forgotten && !it.isNew }.map { it.id }.toSet()

    // New rows keep the order they were typed in, so Save appends them in that order (R3-30).
    private fun MarkDoneUi.toDraft() = JournalDraft(
        notes = notes,
        forgottenIds = forgottenIds(),
        removedIds = removedIds,
        added = rows.filter { it.isNew }.map { NewItem(it.id, it.label, it.forgotten) },
    )

    companion object {
        const val MAX_NOTES = 2_000
        const val SHOW_COUNTER_FROM = 1_600

        fun factory(hikeId: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SentieroApp
                MarkDoneViewModel(hikeId, app.container.tripRepository)
            }
        }
    }
}
