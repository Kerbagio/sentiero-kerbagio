// UI layer (component): the forecast panel on the hike detail screen. It is stateless: it draws
// one ForecastPanelUi and reports the Add area, Retry, suggestion-chip and °C | °F taps. Every state shares
// one minimum height, so the checklist below doesn't jump while the forecast loads (DR-6B).
package com.anthony.sentiero.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.Units
import com.anthony.sentiero.ui.shortDate
import java.time.LocalDate

@Composable
fun ForecastPanel(
    panel: ForecastPanelUi,
    today: LocalDate,
    onAddArea: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    suggestions: List<String> = emptyList(),
    onSuggestion: (String) -> Unit = {},
    units: Units = Units.METRIC,
    onUnitsChange: (Units) -> Unit = {},
) {
    if (panel == ForecastPanelUi.Hidden) return // past or completed: no panel at all

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer, // DESIGN.md: the one tonal panel
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.heightIn(min = 148.dp).padding(16.dp),
        ) {
            when (panel) {
                ForecastPanelUi.Hidden -> Unit

                ForecastPanelUi.NoArea -> {
                    PanelText(stringResource(R.string.forecast_no_area))
                    OutlinedButton(onClick = onAddArea, shape = MaterialTheme.shapes.medium) {
                        Text(stringResource(R.string.add_area))
                    }
                }

                is ForecastPanelUi.TooFar ->
                    PanelText(stringResource(R.string.forecast_too_far, shortDate(panel.from, today)))

                is ForecastPanelUi.Loading -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    PanelText(stringResource(R.string.forecast_loading, panel.place))
                }

                is ForecastPanelUi.Content -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.forecast_title, panel.place, shortDate(panel.date, today)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        UnitsSwitch(units, onUnitsChange)
                    }
                    val d = panel.daily
                    Text(
                        stringResource(
                            R.string.forecast_values,
                            formatTemp(d.minC, units), formatTemp(d.maxC, units), formatPercent(d.rainPct),
                            formatWind(d.windKmh, units), formatUv(d.uv),
                        ),
                        style = MaterialTheme.typography.bodyLarge, // tabular figures come from the theme
                    )
                    if (suggestions.isNotEmpty()) SuggestionChips(suggestions, onSuggestion)
                    Text(
                        stringResource(R.string.forecast_attribution),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                is ForecastPanelUi.Error -> {
                    PanelText(stringResource(if (panel.noRow) R.string.forecast_no_row else R.string.forecast_failed))
                    if (panel.offline) {
                        Text(
                            stringResource(R.string.forecast_offline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            }
        }
    }
}

/** °C | °F (°F also shows wind in mph). The selected segment uses secondary-container (DESIGN.md). */
@Composable
private fun UnitsSwitch(units: Units, onChange: (Units) -> Unit) {
    val labels = listOf(Units.METRIC to R.string.units_celsius, Units.IMPERIAL to R.string.units_fahrenheit)
    SingleChoiceSegmentedButtonRow {
        labels.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = units == value,
                onClick = { onChange(value) },
                shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                icon = {}, // no check mark: two short labels fit beside the title
            ) { Text(stringResource(label)) }
        }
    }
}

/** Rule 19: outlined, neutral, sm corners, never the blaze (DESIGN.md). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionChips(items: List<String>, onTap: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val spoken = stringResource(R.string.suggestion_add, item)
            AssistChip(
                onClick = { onTap(item) },
                label = { Text(item) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                shape = MaterialTheme.shapes.small,
                // TalkBack reads "Add Rain jacket to the list" instead of "Rain jacket".
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = spoken
                    role = Role.Button
                    onClick { onTap(item); true }
                },
            )
        }
    }
}

@Composable
private fun PanelText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
