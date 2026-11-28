// UI layer (component): the forecast panel on the hike detail screen. It is stateless: it draws
// one ForecastPanelUi and reports the Add area and Retry taps. Every state shares one minimum
// height, so the checklist below doesn't jump while the forecast loads (DR-6B).
package com.anthony.sentiero.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.anthony.sentiero.R
import com.anthony.sentiero.ui.shortDate
import java.time.LocalDate

@Composable
fun ForecastPanel(
    panel: ForecastPanelUi,
    today: LocalDate,
    onAddArea: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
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
                    Text(
                        stringResource(R.string.forecast_title, panel.place, shortDate(panel.date, today)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val d = panel.daily
                    Text(
                        stringResource(
                            R.string.forecast_values,
                            formatTemp(d.minC), formatTemp(d.maxC), formatPercent(d.rainPct), formatKmh(d.windKmh), formatUv(d.uv),
                        ),
                        style = MaterialTheme.typography.bodyLarge, // tabular figures come from the theme
                    )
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

@Composable
private fun PanelText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
