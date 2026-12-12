// UI layer (screen): the Map tab. The map is on top and the same spots are rows below it, so every
// spot also works offline and with TalkBack. Opening a spot swaps the rows for its trails and
// "Plan a hike here"; the map above stays free to zoom and drag, which a modal sheet would block.
package com.anthony.sentiero.ui.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.Landmark
import com.anthony.sentiero.domain.Trail
import com.anthony.sentiero.domain.trailLengthKm
import com.anthony.sentiero.domain.trailTitle
import com.anthony.sentiero.domain.walkingMinutes
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandmarkMapScreen(
    viewModel: LandmarkMapViewModel,
    onPlanHike: (landmarkId: String) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState() // kept here, so closing a spot returns to the same row

    // Back closes the spot first, then leaves the tab.
    BackHandler(enabled = state.selected != null, onBack = viewModel::dismiss)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            stringResource(R.string.app_full_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(stringResource(R.string.tab_map), style = MaterialTheme.typography.headlineSmall)
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            MapArea(state, viewModel, modifier = Modifier.fillMaxWidth().weight(0.55f))
            val below = Modifier.fillMaxWidth().weight(0.45f)
            val spot = state.selected
            if (spot == null) {
                SpotList(state.landmarks, listState, onClick = viewModel::select, modifier = below)
            } else {
                SpotPanel(
                    spot = spot,
                    selectedTrail = state.selectedTrail,
                    onTrailClick = viewModel::selectTrail,
                    onPlanHike = { onPlanHike(spot.id) },
                    onClose = viewModel::dismiss,
                    modifier = below,
                )
            }
        }
    }
}

@Composable
private fun SpotList(landmarks: List<Landmark>, listState: LazyListState, onClick: (String) -> Unit, modifier: Modifier) {
    LazyColumn(state = listState, modifier = modifier) {
        item {
            Text(
                stringResource(R.string.map_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                    .semantics { heading() },
            )
        }
        items(landmarks, key = { it.id }) { spot ->
            SpotRow(spot, onClick = { onClick(spot.id) })
            HorizontalDivider()
        }
    }
}

/** The map, a spinner until its style has loaded, or the error with Retry. */
@Composable
private fun MapArea(state: LandmarkMapUiState, viewModel: LandmarkMapViewModel, modifier: Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
        if (state.tiles == MapTiles.Failed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text(stringResource(R.string.map_failed), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                TextButton(onClick = viewModel::retryTiles) { Text(stringResource(R.string.retry)) }
            }
        } else {
            MapLibreView(
                landmarks = state.landmarks,
                selected = state.selected,
                selectedTrail = state.selectedTrail,
                onSpotClick = viewModel::select,
                onLoaded = viewModel::tilesLoaded,
                onFailed = viewModel::tilesFailed,
                modifier = Modifier.fillMaxSize(),
            )
            if (state.tiles == MapTiles.Loading) CircularProgressIndicator()
        }
    }
}

@Composable
private fun SpotRow(spot: Landmark, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(spot.name, style = MaterialTheme.typography.titleLarge)
        Text(
            pluralStringResource(R.plurals.map_spot_meta, spot.trails.size, spot.region, spot.trails.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** One spot's trails, nearest first. The list scrolls on its own, so the button is always visible. */
@Composable
private fun SpotPanel(
    spot: Landmark,
    selectedTrail: Trail?,
    onTrailClick: (Long) -> Unit,
    onPlanHike: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
            Text(
                spot.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close_spot))
            }
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(spot.trails, key = { it.osmId }) { trail ->
                TrailRow(trail, selected = trail == selectedTrail, onClick = { onTrailClick(trail.osmId) })
                HorizontalDivider()
            }
            item {
                Text(
                    stringResource(R.string.trail_time_note) + " " + stringResource(R.string.trail_attribution),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        Button(
            onClick = onPlanHike,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) { Text(stringResource(R.string.plan_a_hike_here)) }
    }
}

@Composable
private fun TrailRow(trail: Trail, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.secondaryContainer else Color.Transparent) // DESIGN.md: selected state
            .selectable(selected = selected, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val km = oneDecimal(trailLengthKm(trail))
        val time = walkingTimeText(walkingMinutes(trail))
        Text(trailTitle(trail), style = MaterialTheme.typography.bodyLarge)
        Text(
            if (trail.kmFromSpot < 1) stringResource(R.string.trail_meta, km, time)
            else stringResource(R.string.trail_meta_away, km, time, oneDecimal(trail.kmFromSpot)),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

/** "3 h", "2 h 30 min" or "30 min"; [minutes] is always a whole number of half hours. */
@Composable
private fun walkingTimeText(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.half_hour)
    minutes % 60 == 0 -> stringResource(R.string.hours, minutes / 60)
    else -> stringResource(R.string.hours_half, minutes / 60)
}

private fun oneDecimal(value: Double) = String.format(Locale.ENGLISH, "%.1f", value)
