// UI layer (component): the "Remind me the evening before" row at the end of an upcoming hike's
// list (2.16). It is stateless: it draws one ReminderRow and reports the switch and the Open
// settings tap. The permission dialog belongs to the screen, and the rules to the domain layer.
package com.anthony.sentiero.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.anthony.sentiero.R
import com.anthony.sentiero.domain.ReminderRow
import com.anthony.sentiero.ui.shortDate
import java.time.LocalDate

@Composable
fun ReminderRowView(row: ReminderRow, today: LocalDate, onToggle: (Boolean) -> Unit, onOpenSettings: () -> Unit) {
    val text = when (row) {
        ReminderRow.TooLate -> stringResource(R.string.reminder_too_late)
        ReminderRow.Off -> stringResource(R.string.reminder_off)
        is ReminderRow.On -> stringResource(R.string.reminder_on, shortDate(row.fireAt.toLocalDate(), today))
        is ReminderRow.Blocked -> stringResource(R.string.reminder_blocked)
    }
    val checked = row is ReminderRow.On || (row is ReminderRow.Blocked && row.reminderOn)
    val enabled = row != ReminderRow.TooLate

    // The text and the switch are one toggle, like a checklist row (easy to tap, one TalkBack stop).
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        // On the same line, because a button below would appear under the phone's navigation bar.
        if (row is ReminderRow.Blocked) {
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.open_settings)) }
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = null) // the whole row toggles
    }
}
