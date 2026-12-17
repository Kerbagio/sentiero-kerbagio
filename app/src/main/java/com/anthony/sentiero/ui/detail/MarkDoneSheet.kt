// UI layer (component): the Mark-as-done bottom sheet ("How did it go?"), shared by the hike
// detail and the Upcoming row, and reused by Edit journal (2.13) with markDone = false. It draws MarkDoneViewModel's draft; every way of closing it with
// unsaved changes (swipe, Back, scrim tap) asks "Discard your notes?" first (DR-2E).
package com.anthony.sentiero.ui.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anthony.sentiero.R

/**
 * Shows the sheet for [hikeId] (nothing when null) and owns its ViewModel. The ViewModel is kept
 * in the host screen's back-stack entry, so the draft survives rotation; it is reset only when the
 * sheet really closes (saved, discarded, or closed with no changes), so the next open starts from
 * the saved data.
 */
@Composable
fun MarkDoneSheetHost(
    hikeId: String?,
    onClose: () -> Unit,
    onSaved: (hikeId: String, markDone: Boolean) -> Unit,
    markDone: Boolean = true, // false = Edit journal (2.13): same sheet, completedAt unchanged
) {
    if (hikeId == null) return
    val viewModel: MarkDoneViewModel = viewModel(key = "markDone-$hikeId", factory = MarkDoneViewModel.factory(hikeId))
    MarkDoneSheet(
        viewModel = viewModel,
        markDone = markDone,
        onClose = {
            viewModel.reset()
            onClose()
        },
        onSaved = { markDone ->
            viewModel.reset()
            onClose()
            onSaved(hikeId, markDone)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkDoneSheet(viewModel: MarkDoneViewModel, markDone: Boolean, onClose: () -> Unit, onSaved: (Boolean) -> Unit) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    val hasChanges by rememberUpdatedState(ui.hasChanges)

    LaunchedEffect(Unit) { viewModel.start() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event -> if (event is MarkDoneEvent.Saved) onSaved(event.markDone) }
    }

    // The gate: swipe, Back and a scrim tap all ask to hide the sheet; with changes we say no and ask.
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden && hasChanges) {
                askDiscard = true
                false
            } else {
                true
            }
        },
    )

    ModalBottomSheet(
        onDismissRequest = onClose, // reached only when the gate let the sheet hide
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow, // DESIGN.md bottom-sheet
    ) {
        // Back skips confirmValueChange in Material 3 (it hides the sheet directly), so with
        // changes we catch it first: the newest enabled Back callback runs before the sheet's own.
        BackHandler(enabled = ui.hasChanges) { askDiscard = true }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.how_did_it_go), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = ui.notes,
                onValueChange = viewModel::onNotesChange,
                label = { Text(stringResource(R.string.notes_heading)) },
                minLines = 3,
                shape = MaterialTheme.shapes.small,
                supportingText = if (ui.notes.length >= MarkDoneViewModel.SHOW_COUNTER_FROM) {
                    { Text(stringResource(R.string.char_counter, ui.notes.length, MarkDoneViewModel.MAX_NOTES)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // Always shown: with zero items it is the header, the helper and the add field (2.10).
            Column {
                Text(stringResource(R.string.anything_forgot), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.forgot_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                ui.rows.forEach { row ->
                    ForgotRow(
                        row = row,
                        onToggle = { viewModel.onToggleForgot(row.id) },
                        onRemove = { viewModel.onRemoveRow(row.id) },
                    )
                }
            }
            OutlinedTextField(
                value = ui.addText,
                onValueChange = viewModel::onAddTextChange,
                placeholder = { Text(stringResource(R.string.add_forgotten_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.onAddForgotten() }),
                shape = MaterialTheme.shapes.small,
                supportingText = if (ui.addText.length >= HikeDetailViewModel.SHOW_COUNTER_FROM) {
                    { Text(stringResource(R.string.char_counter, ui.addText.length, HikeDetailViewModel.MAX_ITEM_LABEL)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            if (ui.saveFailed) {
                Text(stringResource(R.string.save_failed), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = { viewModel.save(markDone) },
                enabled = ui.loaded,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (ui.isSaving) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(stringResource(R.string.save_to_journal))
                }
            }
        }
    }

    if (askDiscard) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(stringResource(R.string.discard_notes_title)) },
            confirmButton = {
                TextButton(onClick = {
                    askDiscard = false
                    onClose() // writes nothing; removing the sheet from the screen skips the gate
                }) { Text(stringResource(R.string.discard)) }
            },
            dismissButton = {
                TextButton(onClick = { askDiscard = false }) { Text(stringResource(R.string.keep_editing)) }
            },
        )
    }
}

/**
 * One sheet row. Checkbox = "I forgot this"; the label part is one toggle for touch and TalkBack.
 * Rows the user added (new, or added after an earlier hike) also get ✕ ("Remove <label>").
 */
@Composable
private fun ForgotRow(row: SheetRow, onToggle: () -> Unit, onRemove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .toggleable(value = row.forgotten, role = Role.Checkbox) { onToggle() },
        ) {
            Checkbox(checked = row.forgotten, onCheckedChange = null)
            Text(row.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
        }
        if (row.removable) {
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.remove_item, row.label),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
