// JVM test for the Completed row rules (DR-7A), without a ViewModel or Room.
// Card: protects=the date line, blank notes showing "No notes", and the "+N more" count;
// fails_when=spaces count as notes, the count includes the first item, or the year shows this
// year; no_claim=the row's layout (checked on the phone)
package com.anthony.sentiero.ui.completed

import com.anthony.sentiero.domain.CompletedSummary
import com.anthony.sentiero.domain.Difficulty
import com.anthony.sentiero.domain.Hike
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class CompletedRowTest {

    private val today = LocalDate.of(2026, 11, 28)
    private fun summary(notes: String, forgotten: Int, first: String?) = CompletedSummary(
        Hike("h", "Chouf Cedars", LocalDate.of(2026, 10, 25), Difficulty.EASY, notes = notes,
            completedAt = Instant.parse("2026-10-25T18:00:00Z")),
        totalCount = 10, forgottenCount = forgotten, firstForgotten = first,
    )

    @Test
    fun rowShowsDateNotesAndForgottenCount() {
        val row = summary("  Windy at the top.  ", forgotten = 3, first = "Headlamp").toRow(today)
        assertEquals("Sun 25 Oct · Easy", row.dateLabel)
        assertEquals("Windy at the top.", row.notes)
        assertEquals(ForgotTag("Headlamp", more = 2), row.forgot)
    }

    @Test
    fun blankNotesAndNothingForgottenShowNoTag() {
        val row = summary("   ", forgotten = 0, first = null).toRow(today)
        assertNull(row.notes)
        assertNull(row.forgot)
    }
}
