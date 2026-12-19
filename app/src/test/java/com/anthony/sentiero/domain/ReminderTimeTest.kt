// JVM test for ReminderTime (2.16, CEO-5).
// Card: protects=18:00 the day before and the too-late cut-off; fails_when=the hour, the day or the
// cut-off changes; no_claim=when WorkManager really runs the job (Android may delay it)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {

    private val beirut = ZoneId.of("Asia/Beirut")
    private val hikeDate = LocalDate.of(2026, 12, 26)
    private fun at(day: Int, hour: Int, minute: Int) = ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, beirut)

    @Test
    fun firesAt18TheEveningBefore() = assertEquals(at(25, 18, 0), reminderAt(hikeDate, now = at(25, 17, 59)))

    @Test
    fun exactly18IsTooLate() = assertNull(reminderAt(hikeDate, now = at(25, 18, 0)))

    @Test
    fun laterIsTooLate() = assertNull(reminderAt(hikeDate, now = at(26, 7, 0)))
}
