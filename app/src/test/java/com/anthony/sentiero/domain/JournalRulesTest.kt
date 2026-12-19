// JVM test for JournalRules (rules 13 and 14, CEO-7, DR-7B).
// Card: protects=same-route matching, the excerpt and search matching; fails_when=case or trim handling changes,
// a hike matches itself, the wrong match wins, or the excerpt is cut wrongly; no_claim=the note
// row's look and its tap (phone)
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class JournalRulesTest {

    private fun hike(id: String, route: String, date: LocalDate = LocalDate.of(2026, 10, 25), done: Boolean = false) =
        Hike(id, route, date, Difficulty.MODERATE, completedAt = if (done) Instant.parse("2026-10-25T18:00:00Z") else null)

    private fun summary(hike: Hike) = CompletedSummary(hike, totalCount = 12, forgottenCount = 0, firstForgotten = null)

    @Test
    fun matchIsCaseInsensitiveTrimmedAndNeverItself() {
        val upcoming = hike("new", "jabal moussa reserve ")
        val done = hike("old", "Jabal Moussa Reserve", done = true)
        val shorter = hike("short", "Jabal Moussa", done = true)

        assertEquals("old", sameRouteMatch(upcoming, listOf(summary(shorter), summary(done)))?.id)
        assertNull(sameRouteMatch(hike("x", "Jabal Moussa Reserve"), listOf(summary(shorter)))) // CEO-7
        assertNull(sameRouteMatch(done, listOf(summary(done)))) // itself
    }

    @Test
    fun theMostRecentInCompletedOrderWins() {
        val newer = hike("newer", "Qadisha Valley", LocalDate.of(2026, 11, 28), done = true)
        val older = hike("older", "Qadisha Valley", LocalDate.of(2026, 10, 3), done = true)

        assertEquals("newer", sameRouteMatch(hike("next", "Qadisha Valley"), listOf(summary(newer), summary(older)))?.id)
    }

    @Test
    fun searchMatchesRouteOrNotesInAnyCaseAndBlankMatchesAll() {
        val chouf = summary(hike("h", "Chouf Cedars", done = true).copy(notes = "Mud near the spring."))

        assertTrue(matchesQuery(chouf, "mud"))     // notes
        assertTrue(matchesQuery(chouf, " CEDAR ")) // route, trimmed
        assertTrue(matchesQuery(chouf, "  "))
        assertFalse(matchesQuery(chouf, "zzz"))
    }

    @Test
    fun blankNotesGiveNoExcerpt() {
        assertNull(noteExcerpt(""))
        assertNull(noteExcerpt("  \n\t "))
        assertEquals("Start earlier, parking full by 10.", noteExcerpt("  Start earlier,\n parking   full by 10. "))
    }

    @Test
    fun longNotesAreCutAt140CharactersPlusAnEllipsis() {
        val notes = "a".repeat(139) + " " + "b".repeat(50) // the cut lands on the space, which is trimmed

        val excerpt = noteExcerpt(notes)!!

        assertEquals("a".repeat(139) + "…", excerpt)
        assertEquals("x".repeat(140), noteExcerpt("x".repeat(140))) // exactly 140: no ellipsis
        assertEquals("x".repeat(140) + "…", noteExcerpt("x".repeat(141)))
    }
}
