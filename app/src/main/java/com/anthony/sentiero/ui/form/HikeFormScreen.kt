// UI layer (screen): the New hike form, and the Edit hike form (2.14) when the ViewModel is editing.
// It shows HikeFormViewModel's state and sends every change back to it; the only state kept
// here is whether the date dialog is open.
package com.anthony.sentiero.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.StartingList
import com.anthony.sentiero.domain.label
import com.anthony.sentiero.domain.templateFor
import com.anthony.sentiero.ui.components.AreaSearchField
import com.anthony.sentiero.ui.shortDate
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneOffset
import androidx.compose.ui.res.stringResource
import com.anthony.sentiero.R
import com.anthony.sentiero.ui.components.sentieroTopBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HikeFormScreen(
    viewModel: HikeFormViewModel,
    onBack: () -> Unit,
    onSaved: (SavedHike) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val areaUi by viewModel.areaSearch.ui.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val saveFailedText = stringResource(R.string.save_failed)

    // 2.14: the hike being edited was deleted meanwhile, so there is nothing to edit.
    LaunchedEffect(state.editTargetGone) {
        if (state.editTargetGone) onBack()
    }

    // Show "Couldn't save" once, then tell the ViewModel it was seen.
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) {
            snackbarHostState.showSnackbar(saveFailedText)
            viewModel.onSaveErrorShown()
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(), // the form ends where the keyboard starts, so it can scroll to the results
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = sentieroTopBarColors(),
                title = { Text(stringResource(if (state.isEditing) R.string.edit_hike else R.string.new_hike)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                shape = MaterialTheme.shapes.small, // DESIGN.md: text fields use sm corners
                value = state.routeName,
                onValueChange = viewModel::onRouteNameChange,
                label = { Text(stringResource(R.string.route_name)) },
                singleLine = true,
                supportingText = if (state.routeName.length >= HikeFormViewModel.SHOW_COUNTER_FROM) {
                    { Text(stringResource(R.string.char_counter, state.routeName.length, HikeFormViewModel.MAX_ROUTE_NAME)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // A read-only field that opens the date dialog when tapped.
            val dateLabel = stringResource(R.string.date)
            val dateText = state.date?.let { shortDate(it, LocalDate.now()) } ?: ""
            val noDateText = stringResource(R.string.date_not_set)
            Box {
                OutlinedTextField(
                    shape = MaterialTheme.shapes.small, // DESIGN.md: text fields use sm corners
                    value = dateText,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(dateLabel) },
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}, // the button below speaks for it
                )
                TextButton(
                    onClick = { showDatePicker = true },
                    // It has no text of its own, so TalkBack gets the label and the chosen date.
                    modifier = Modifier.matchParentSize().semantics {
                        contentDescription = dateLabel
                        stateDescription = dateText.ifEmpty { noDateText }
                    },
                ) {}
            }

            Text(stringResource(R.string.difficulty), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Difficulty.entries.forEachIndexed { index, difficulty ->
                    SegmentedButton(
                        selected = state.difficulty == difficulty,
                        onClick = { viewModel.onDifficultyPicked(difficulty) },
                        shape = SegmentedButtonDefaults.itemShape(index, Difficulty.entries.size),
                    ) { Text(difficulty.label) }
                }
            }
            if (state.isEditing) {
                // 2.14, answer 3: the list was made when the hike was created and stays as it is.
                Text(
                    stringResource(R.string.difficulty_keeps_list),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Row order (DR Pass 1): name, date, difficulty, area, list, Save.
            AreaSearchField(
                ui = areaUi,
                onTextChange = viewModel.areaSearch::onTextChange,
                onSubmit = viewModel.areaSearch::submit,
                onRetry = viewModel.areaSearch::retry,
                onPick = viewModel.areaSearch::pick,
                onClear = viewModel.areaSearch::clear,
                unpickedHint = stringResource(R.string.area_unpicked_hint),
            )

            if (!state.isEditing) { // an existing hike already has its list
                Text(stringResource(R.string.list_starts_from), style = MaterialTheme.typography.labelLarge)
                ListSourceChips(state, viewModel::onLastHikePicked, viewModel::onStartingListPicked)
            }

            Button(
                onClick = { viewModel.save(onSaved) },
                enabled = state.canSave,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(if (state.isEditing) R.string.save_changes else R.string.save_hike)) }
        }
    }

    if (showDatePicker) {
        // The picker works in UTC milliseconds, so convert with UTC (never the phone's zone),
        // otherwise the saved day can be off by one.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        viewModel.onDatePicked(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/**
 * "Packing list starts from": the last hike (only when one is completed, rule 12) or one of the
 * starting lists (2.29), with its item count once a difficulty is picked. Exactly one is selected;
 * a long route name is cut to one line, the count stays.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListSourceChips(state: HikeFormUiState, onLastHike: () -> Unit, onList: (StartingList) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.lastHike?.let { last ->
            FilterChip(
                selected = state.startsFromLastHike,
                onClick = onLastHike,
                label = {
                    Row {
                        Text(
                            stringResource(R.string.last_hike_chip, last.routeName),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false).widthIn(max = 220.dp),
                        )
                        Text(pluralStringResource(R.plurals.last_hike_items, last.totalCount, last.totalCount))
                    }
                },
            )
        }
        StartingList.entries.forEach { list ->
            val name = stringResource(list.nameRes)
            val count = state.difficulty?.let { templateFor(it, list).size }
            FilterChip(
                selected = !state.startsFromLastHike && state.startingList == list,
                onClick = { onList(list) },
                label = { Text(if (count == null) name else stringResource(R.string.list_with_count, name, count)) },
            )
        }
    }
}

private val StartingList.nameRes: Int
    get() = when (this) {
        StartingList.DAY_HIKE -> R.string.list_day_hike
        StartingList.WINTER -> R.string.list_winter
        StartingList.OVERNIGHT -> R.string.list_overnight
    }
