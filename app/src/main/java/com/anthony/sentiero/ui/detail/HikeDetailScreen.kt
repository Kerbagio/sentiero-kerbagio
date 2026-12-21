// UI layer (screen): the saved hike, its forecast panel and its packing checklist; a completed
// hike opens read-only in journal mode with its notes (2.5). Items carried over from the last hike
// wear the "Forgot last time" tag and, on arrival from the form, a short fading tint (2.9). It only draws
// HikeDetailViewModel's state and reports ticks, adds, deletes and area picks; it never writes to the database itself.
package com.anthony.sentiero.ui.detail

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.anthony.sentiero.reminder.canNotify
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.PackingItem
import com.anthony.sentiero.ui.components.AreaSearchField
import com.anthony.sentiero.ui.components.MemoryTag
import com.anthony.sentiero.ui.components.sentieroTopBarColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontStyle
import java.time.LocalDate
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.union
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HikeDetailScreen(
    viewModel: HikeDetailViewModel,
    onBack: () -> Unit,
    onOpenHike: (String) -> Unit,      // 2.11: the same-route note opens that journal entry
    onEditHike: () -> Unit,            // 2.14: the ⋮ menu's "Edit hike" opens the form in edit mode
    fromLastHike: Boolean = false,     // 2.9: the list was just copied from the last hike
    fellBackToBasics: Boolean = false, // 2.9: the last hike was gone, so the template was used
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val addText by viewModel.addText.collectAsStateWithLifecycle()
    val forecast by viewModel.forecast.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val units by viewModel.units.collectAsStateWithLifecycle()
    val reminder by viewModel.reminder.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() } // only for date labels; the ViewModel decides with its clock
    var showAddArea by rememberSaveable { mutableStateOf(false) }
    var sheetFor by rememberSaveable { mutableStateOf<String?>(null) } // an open sheet survives rotation
    var editingJournal by rememberSaveable { mutableStateOf(false) }   // 2.13: the sheet saves without marking done
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val movedText = stringResource(R.string.moved_to_completed)
    val undoText = stringResource(R.string.undo)
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // 2.16: the permission is asked only when the user turns a reminder on, never at startup.
    val askToNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            viewModel.onNotificationsChecked(true)
            viewModel.onReminderToggle(true)
        } else {
            viewModel.onNotificationsDenied()
        }
    }
    LifecycleResumeEffect(Unit) {
        viewModel.onNotificationsChecked(canNotify(context))
        onPauseOrDispose { }
    }

    // The arrival tint plays once per visit from the form; rotation doesn't replay it.
    var arrivalPlayed by rememberSaveable { mutableStateOf(false) }
    val hasContent = state is HikeDetailUiState.Content
    LaunchedEffect(hasContent) {
        if (hasContent && fromLastHike && !arrivalPlayed) {
            delay(ARRIVAL_MS.toLong())
            arrivalPlayed = true
        }
    }

    // T6: say once that the last hike was gone; the saveable flag stops a repeat on rotation.
    var fallbackShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (fellBackToBasics && !fallbackShown) {
            fallbackShown = true
            snackbarHostState.showSnackbar(context.getString(R.string.fell_back_to_basics))
        }
    }

    // Each event from the ViewModel becomes one snackbar. collectLatest closes the old one when a new
    // event arrives, so Undo always belongs to the item deleted last.
    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is HikeDetailEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.item_deleted, event.item.label),
                        actionLabel = context.getString(R.string.undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.onUndoDelete(event.item)
                }
                HikeDetailEvent.SaveFailed ->
                    snackbarHostState.showSnackbar(context.getString(R.string.save_failed))
                HikeDetailEvent.MovedBack ->
                    snackbarHostState.showSnackbar(context.getString(R.string.moved_back_to_upcoming))
            }
        }
    }

    Scaffold(
        // Also leave room for the keyboard, so the "+ Add item" field at the bottom stays visible.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            // Rule 4: only from the hike date, and never in journal mode. The screen's one filled action.
            val s = state
            if (s is HikeDetailUiState.Content && s.canMarkDone) {
                Button(
                    onClick = {
                        editingJournal = false
                        sheetFor = viewModel.hikeId
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                ) { Text(stringResource(R.string.mark_as_done)) }
            }
        },
        topBar = {
            TopAppBar(
                colors = sentieroTopBarColors(),
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    // The ⋮ menu, in upcoming and journal mode alike.
                    val menuState = state
                    if (menuState is HikeDetailUiState.Content) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (!menuState.journal) {
                                    // 2.14: upcoming mode only; a completed hike's details are its history.
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.edit_hike)) },
                                        onClick = {
                                            menuOpen = false
                                            onEditHike()
                                        },
                                    )
                                    // 2.19: a plan to send to friends; a completed hike's notes stay private.
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.share_hike)) },
                                        onClick = {
                                            menuOpen = false
                                            shareHike(context, menuState)
                                        },
                                    )
                                }
                                if (menuState.journal) {
                                    // 2.12: journal mode only. We stay on this screen.
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.move_back_to_upcoming)) },
                                        onClick = {
                                            menuOpen = false
                                            viewModel.moveBack()
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.delete)) },
                                    onClick = {
                                        menuOpen = false
                                        confirmDelete = true
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (val s = state) {
            HikeDetailUiState.Loading -> Unit

            // Deleted from here: leave once, drawing nothing, so "no longer exists" never flashes.
            HikeDetailUiState.Deleted -> LaunchedEffect(Unit) { onBack() }

            HikeDetailUiState.NotFound -> Column(Modifier.padding(padding).padding(16.dp)) {
                Text(stringResource(R.string.hike_not_found))
                Button(onClick = onBack, shape = MaterialTheme.shapes.medium, modifier = Modifier.padding(top = 16.dp)) { Text(stringResource(R.string.back)) }
            }

            is HikeDetailUiState.Content -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
            ) {
                item {
                    Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                        Text(s.title, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            s.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (s.journal) {
                            // Journal mode (2.5): the notes come right after the date line.
                            Text(
                                stringResource(R.string.notes_heading),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
                            )
                            Text(
                                s.notes ?: stringResource(R.string.no_notes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (s.notes == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                fontStyle = if (s.notes == null) FontStyle.Italic else FontStyle.Normal,
                            )
                            // 2.13: the same sheet, saved without a snackbar; the hike stays in Completed.
                            TextButton(
                                onClick = {
                                    editingJournal = true
                                    sheetFor = viewModel.hikeId
                                },
                                contentPadding = PaddingValues(horizontal = 0.dp),
                            ) { Text(stringResource(R.string.edit_journal)) }
                        }
                        s.sameRoute?.let { note -> SameRouteRow(note, onClick = { onOpenHike(note.hikeId) }) }
                        // DR-1B order: title, date line, forecast panel, then packing.
                        // (A completed hike's panel is Hidden, so it draws nothing.)
                        ForecastPanel(
                            panel = forecast,
                            today = today,
                            onAddArea = {
                                viewModel.addAreaSearch.clear() // the sheet always opens empty
                                showAddArea = true
                            },
                            onRetry = viewModel::retryForecast,
                            modifier = Modifier.padding(top = 16.dp),
                            suggestions = suggestions,
                            onSuggestion = viewModel::onSuggestionTap,
                            units = units,
                            onUnitsChange = viewModel::onUnitsChange,
                        )
                        if (s.total == 0 && !s.journal) {
                            // Zero items (DR-2B): no "0 of 0" header, just an invitation to add.
                            Text(
                                stringResource(R.string.list_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
                            )
                        } else if (s.total > 0) {
                            Text(
                                stringResource(R.string.packing_progress, s.packed, s.total),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 24.dp),
                            )
                            LinearProgressIndicator(
                                progress = { s.packed.toFloat() / s.total },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            )
                        }
                    }
                }
                items(s.items, key = { it.id }) { item ->
                    if (s.journal) {
                        JournalRow(item)
                    } else {
                        PackingRow(
                            item,
                            arrival = fromLastHike && !arrivalPlayed && item.carriedOver,
                            onTick = { checked -> viewModel.onTick(item.id, checked) },
                            onDelete = { viewModel.onDelete(item.id) },
                        )
                    }
                }
                if (!s.journal) {
                    // A fixed key keeps the field (and its focus) when rows are added above it.
                    item(key = "add-item") {
                        AddItemField(
                            text = addText,
                            onTextChange = viewModel::onAddTextChange,
                            onSubmit = viewModel::onAddSubmit,
                        )
                    }
                    reminder?.let { row ->
                        item(key = "reminder") {
                            ReminderRowView(
                                row, today,
                                onToggle = { on ->
                                    when {
                                        !on || canNotify(context) -> viewModel.onReminderToggle(on)
                                        // Android 13+ has a permission dialog; before that, only the settings.
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                                            askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        else -> {
                                            viewModel.onNotificationsChecked(false)
                                            viewModel.onNotificationsDenied()
                                        }
                                    }
                                },
                                onOpenSettings = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    val s = state
    if (confirmDelete && s is HikeDetailUiState.Content) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_hike_title, s.title)) },
            text = { Text(stringResource(R.string.delete_hike_text)) },
            // Both plain text buttons: DESIGN.md keeps red for real errors.
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteHike()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (showAddArea) {
        AddAreaSheet(viewModel, onDismiss = { showAddArea = false })
    }

    MarkDoneSheetHost(
        hikeId = sheetFor,
        markDone = !editingJournal,
        onClose = { sheetFor = null },
        onSaved = { _, markDone ->
            if (markDone) scope.launch {
                // DR-1C: we stay here; Room re-emits and the screen turns into journal mode.
                val result = snackbarHostState.showSnackbar(movedText, actionLabel = undoText, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) viewModel.reopen()
            }
        },
    )
}

/** "Add area": the same search field as the form; picking a place saves it and closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAreaSheet(viewModel: HikeDetailViewModel, onDismiss: () -> Unit) {
    val areaUi by viewModel.addAreaSearch.ui.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onDismiss, // dismissing writes nothing
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Text(
                stringResource(R.string.add_area),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp),
            )
            AreaSearchField(
                ui = areaUi,
                onTextChange = viewModel.addAreaSearch::onTextChange,
                onSubmit = viewModel.addAreaSearch::submit,
                onRetry = viewModel.addAreaSearch::retry,
                onPick = { place ->
                    viewModel.onAreaPicked(place)
                    onDismiss()
                },
                onClear = viewModel.addAreaSearch::clear,
                unpickedHint = null,
            )
        }
    }
}

/**
 * Journal mode: the same row, read-only. No toggle and no ✕; an item forgotten on this hike
 * carries the memory tag. TalkBack reads it as one sentence: "Headlamp, not packed, forgot".
 */
@Composable
private fun JournalRow(item: PackingItem) {
    val state = stringResource(if (item.isPacked) R.string.state_packed else R.string.state_not_packed)
    val forgot = stringResource(R.string.forgot_tag)
    val spoken = listOfNotNull(item.label, state, forgot.lowercase().takeIf { item.forgotten }).joinToString(", ")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        Checkbox(checked = item.isPacked, onCheckedChange = null) // null: it can't be toggled
        Text(
            item.label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (item.isPacked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (item.forgotten) MemoryTag(forgot)
    }
}

/** DESIGN.md Motion: the arrival tint fades over 0.9 s with an emphasized-decelerate curve. */
private const val ARRIVAL_MS = 900
private val ArrivalEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * The checkbox and label are one toggle (easy to tap, read by TalkBack as one element);
 * the ✕ beside it is its own 48dp button. A carried-over item wears the memory tag, and with
 * [arrival] its background starts tinted and fades out. Compose follows the system animator
 * scale, so with "Remove animations" on, the tint ends at once and never shows.
 */
@Composable
private fun PackingRow(item: PackingItem, arrival: Boolean, onTick: (Boolean) -> Unit, onDelete: () -> Unit) {
    val tint = MaterialTheme.colorScheme.tertiaryContainer
    val fade = remember { Animatable(if (arrival) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (fade.value > 0f) fade.animateTo(0f, tween(ARRIVAL_MS, easing = ArrivalEasing))
    }
    val forgotLastTime = stringResource(R.string.forgot_last_time)
    val packedState = stringResource(if (item.isPacked) R.string.state_packed else R.string.state_not_packed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind { drawRect(tint.copy(alpha = fade.value)) } // read while drawing: no recomposition per frame
            .padding(start = 16.dp, end = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .toggleable(value = item.isPacked, role = Role.Checkbox, onValueChange = onTick)
                // TalkBack (DR-6B): "Headlamp, not packed, forgot last time".
                .semantics {
                    if (item.carriedOver) stateDescription = "$packedState, ${forgotLastTime.lowercase()}"
                },
        ) {
            Checkbox(checked = item.isPacked, onCheckedChange = null)
            Text(
                item.label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.isPacked) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 16.dp).weight(1f, fill = false),
            )
            if (item.carriedOver) {
                // Its text is already in the state description, so TalkBack doesn't read it twice.
                MemoryTag(forgotLastTime, Modifier.padding(start = 8.dp).clearAndSetSemantics {})
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.delete_item, item.label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "+ Add item": Done on the keyboard or the + button adds; the keyboard stays open for the next one. */
@Composable
private fun AddItemField(text: String, onTextChange: (String) -> Unit, onSubmit: () -> Unit) {
    OutlinedTextField(
        shape = MaterialTheme.shapes.small, // DESIGN.md: text fields use sm corners
        value = text,
        onValueChange = onTextChange,
        placeholder = { Text(stringResource(R.string.add_item_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        trailingIcon = {
            IconButton(onClick = onSubmit) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_item))
            }
        },
        supportingText = if (text.length >= HikeDetailViewModel.SHOW_COUNTER_FROM) {
            { Text(stringResource(R.string.char_counter, text.length, HikeDetailViewModel.MAX_ITEM_LABEL)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/**
 * Rule 14 (DR-7B): the same route in the journal, styled as the memory tag because it is something
 * the app remembered. The whole row opens that journal entry; TalkBack reads it as a button.
 */
@Composable
private fun SameRouteRow(note: SameRouteNote, onClick: () -> Unit) {
    val text = if (note.excerpt == null) {
        stringResource(R.string.same_route_date, note.dateLabel)
    } else {
        stringResource(R.string.same_route_note, note.dateLabel, note.excerpt)
    }
    val openLabel = stringResource(R.string.open_journal_entry)
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .padding(top = 8.dp)
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick),
    ) {
        MemoryTag(text)
    }
}
