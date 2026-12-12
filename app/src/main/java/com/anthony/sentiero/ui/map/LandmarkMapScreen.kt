// UI layer (screen): the Map tab. The map is on top and the same spots are rows below it, so every
// spot also works offline and with TalkBack. A spot opens a sheet with its trails and
// "Plan a hike here". It draws LandmarkMapViewModel's state and passes taps back to it.
package com.anthony.sentiero.ui.map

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandmarkMapScreen(
    viewModel: LandmarkMapViewModel,
    onPlanHike: (landmarkId: String) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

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
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(0.45f)) {
                item {
                    Text(
                        stringResource(R.string.map_heading),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                            .semantics { heading() },
                    )
                }
                items(state.landmarks, key = { it.id }) { spot ->
                    SpotRow(spot, onClick = { viewModel.select(spot.id) })
                    HorizontalDivider()
                }
            }
        }
    }

    state.selected?.let { spot ->
        SpotSheet(
            spot = spot,
            selectedTrailId = state.selectedTrailId,
            onTrailClick = viewModel::selectTrail,
            onPlanHike = {
                viewModel.dismiss() // so Back from the form shows the map, not this sheet again
                onPlanHike(spot.id)
            },
            onDismiss = viewModel::dismiss,
        )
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
                selectedTrailId = state.selectedTrailId,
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

/**
 * One spot's trails. The sheet stays under half the screen and doesn't darken what is behind it,
 * so the trail it draws on the map stays visible; with many trails, the list scrolls on its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpotSheet(
    spot: Landmark,
    selectedTrailId: Long?,
    onTrailClick: (Long) -> Unit,
    onPlanHike: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow, // DESIGN.md bottom-sheet
        scrimColor = Color.Transparent,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.45f).dp)
                .padding(bottom = 16.dp),
        ) {
            Text(
                spot.name,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
            )
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(spot.trails, key = { it.osmId }) { trail ->
                    TrailRow(trail, selected = trail.osmId == selectedTrailId, onClick = { onTrailClick(trail.osmId) })
                    HorizontalDivider()
                }
            }
            Button(
                onClick = onPlanHike,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) { Text(stringResource(R.string.plan_a_hike_here)) }
            Text(
                stringResource(R.string.trail_attribution),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun TrailRow(trail: Trail, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) colors.secondaryContainer else Color.Transparent) // DESIGN.md: selected state
            .selectable(selected = selected, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(trailTitle(trail), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.trail_km, String.format(Locale.ENGLISH, "%.1f", trailLengthKm(trail))),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
