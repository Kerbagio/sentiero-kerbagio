// JVM test for the message "Share hike" sends (2.19).
// Card: protects=a friend gets the route, date, place and full list; fails_when=a line is missing, or a
// hike without an area or items shares an empty heading; no_claim=the share sheet itself (phone)
package com.anthony.sentiero.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareHikeTest {

    @Test
    fun fullMessage() {
        assertEquals(
            """
            Chouf Cedars Loop
            Sat 2 Jan 2027 · Moderate
            Near Barouk, Mount Lebanon

            What to bring:
            - Water
            - Headlamp
            """.trimIndent(),
            shareText(
                "Chouf Cedars Loop", "Sat 2 Jan 2027 · Moderate", "Near Barouk, Mount Lebanon",
                "What to bring:", listOf("Water", "Headlamp"),
            ),
        )
    }

    @Test
    fun withoutAreaOrItemsOnlyTheDetails() {
        assertEquals(
            "Chouf Cedars Loop\nSat 2 Jan 2027 · Moderate",
            shareText("Chouf Cedars Loop", "Sat 2 Jan 2027 · Moderate", near = null, "What to bring:", emptyList()),
        )
    }
}
