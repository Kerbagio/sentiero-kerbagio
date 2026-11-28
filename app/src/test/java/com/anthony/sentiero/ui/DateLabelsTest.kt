// JVM test for shortDate (decision 3), the one date format in the app.
// Card: protects=dates read "Sat 5 Dec", gain the year only outside this year, and stay English
// on a phone set to another language; fails_when=the year shows for this year, is missing for
// another, or the phone's locale changes the words; no_claim=how the label is laid out on screen
package com.anthony.sentiero.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class DateLabelsTest {

    private val today = LocalDate.of(2026, 11, 28)

    @Test
    fun yearShowsOnlyOutsideThisYear() {
        assertEquals("Sat 5 Dec", shortDate(LocalDate.of(2026, 12, 5), today))
        assertEquals("Sat 25 Oct 2025", shortDate(LocalDate.of(2025, 10, 25), today))
        assertEquals("Fri 1 Jan 2027", shortDate(LocalDate.of(2027, 1, 1), today))
    }

    @Test
    fun staysEnglishOnAFrenchPhone() {
        val saved = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRENCH)
            assertEquals("Sat 5 Dec", shortDate(LocalDate.of(2026, 12, 5), today))
        } finally {
            Locale.setDefault(saved)
        }
    }
}
