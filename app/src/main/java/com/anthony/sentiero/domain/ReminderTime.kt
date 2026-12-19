// Domain layer (pure rules): when the evening-before reminder fires, and what its row on the
// detail screen shows (2.16). Plain Kotlin with no Android imports, so the cut-off at 18:00 and
// the row's states are tested on the JVM without a phone or a permission dialog.
package com.anthony.sentiero.domain

import java.time.LocalDate
import java.time.ZonedDateTime

/** 18:00 the evening before the hike, or null when that moment has already passed (too late). */
fun reminderAt(hikeDate: LocalDate, now: ZonedDateTime): ZonedDateTime? =
    hikeDate.minusDays(1).atTime(18, 0).atZone(now.zone).takeIf { it.isAfter(now) }

/** What the reminder row shows (DR-2F). */
sealed interface ReminderRow {
    data object TooLate : ReminderRow
    data object Off : ReminderRow
    data class On(val fireAt: ZonedDateTime) : ReminderRow

    /** Android won't show our notifications. The switch still shows the saved choice. */
    data class Blocked(val reminderOn: Boolean) : ReminderRow
}

/** The first match wins. [deniedThisVisit]: the user just said no to the permission dialog. */
fun reminderRow(
    reminderOn: Boolean, fireAt: ZonedDateTime?, notificationsEnabled: Boolean, deniedThisVisit: Boolean,
): ReminderRow = when {
    fireAt == null -> ReminderRow.TooLate
    !notificationsEnabled && (reminderOn || deniedThisVisit) -> ReminderRow.Blocked(reminderOn)
    reminderOn -> ReminderRow.On(fireAt)
    else -> ReminderRow.Off
}
