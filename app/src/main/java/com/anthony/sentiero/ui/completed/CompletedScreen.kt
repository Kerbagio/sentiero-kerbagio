// UI layer (screen): the Completed tab, the trail journal. It draws CompletedViewModel's rows
// (route, date, two lines of notes, what was forgotten), with a search field on top from 3
// hikes on (2.15), and passes taps up to the NavHost.
package com.anthony.sentiero.ui.completed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.sentiero.R
import com.anthony.sentiero.ui.components.MemoryTag
import com.anthony.sentiero.ui.components.sentieroTopBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompletedScreen(
    viewModel: CompletedViewModel,
    onOpenHike: (String) -> Unit,
    onGoToUpcoming: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = sentieroTopBarColors(),
                title = {
                    Column {
                        Text(
                            stringResource(R.string.app_full_name),
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(stringResource(R.string.tab_completed), style = MaterialTheme.typography.headlineSmall)
                    }
                },
            )
        },
        bottomBar = bottomBar,
    ) { padding ->
        when (val s = state) {
            CompletedUiState.Loading -> Unit // draw nothing for the split second Room needs

            CompletedUiState.Empty -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(R.string.completed_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onGoToUpcoming, shape = MaterialTheme.shapes.medium, modifier = Modifier.padding(top = 16.dp)) {
                    Text(stringResource(R.string.go_to_upcoming))
                }
            }

            is CompletedUiState.Content -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding,
            ) {
                if (s.showSearch) item(key = "search") {
                    JournalSearchField(query, onQueryChange = viewModel::onQueryChange)
                }
                if (s.rows.isEmpty()) item(key = "no-match") {
                    NoMatch(query.trim(), onClear = { viewModel.onQueryChange("") })
                }
                items(s.rows, key = { it.id }) { row ->
                    CompletedRowView(row, onClick = { onOpenHike(row.id) })
                    HorizontalDivider()
                }
            }
        }
    }
}

/** Rule 13: filters as you type, so the keyboard's Search key only hides the keyboard. */
@Composable
private fun JournalSearchField(query: String, onQueryChange: (String) -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.journal_search)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) null else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.journal_search_clear))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.small, // DESIGN.md: text fields use sm corners
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun NoMatch(query: String, onClear: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.journal_no_match, query),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onClear) { Text(stringResource(R.string.clear)) }
    }
}

/** DR-7A: route, date line, two lines of notes, and the memory tag when something was forgotten. */
@Composable
private fun CompletedRowView(row: CompletedRow, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(row.routeName, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(row.dateLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            row.notes ?: stringResource(R.string.no_notes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontStyle = if (row.notes == null) FontStyle.Italic else FontStyle.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        row.forgot?.let { forgot ->
            MemoryTag(
                if (forgot.more == 0) stringResource(R.string.forgot_one, forgot.first)
                else stringResource(R.string.forgot_more, forgot.first, forgot.more),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
