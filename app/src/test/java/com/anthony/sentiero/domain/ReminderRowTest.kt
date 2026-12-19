// JVM test for the reminder row's states (2.16, DR-2F).
// Card: protects=the order of the rules; fails_when=a hike that is too close offers a reminder, or a
// denied permission still looks like the reminder will arrive; no_claim=the permission dialog (phone)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZonedDateTime

class ReminderRowTest {

    private val fireAt = ZonedDateTime.parse("2026-12-25T18:00:00+02:00")

    @Test
    fun tooLateWinsOverEverything() {
        assertEquals(
            ReminderRow.TooLate,
            reminderRow(reminderOn = true, fireAt = null, notificationsEnabled = false, deniedThisVisit = true),
        )
    }

    @Test
    fun blockedOnlyWhenTheUserWantsItOrJustDenied() {
        fun row(on: Boolean, enabled: Boolean, denied: Boolean) = reminderRow(on, fireAt, enabled, denied)

        assertEquals(ReminderRow.Blocked(reminderOn = false), row(on = false, enabled = false, denied = true))
        assertEquals(ReminderRow.Blocked(reminderOn = true), row(on = true, enabled = false, denied = false))
        assertEquals(ReminderRow.Off, row(on = false, enabled = false, denied = false)) // never asked yet
        assertEquals(ReminderRow.On(fireAt), row(on = true, enabled = true, denied = true)) // allowed in settings since
    }
}
