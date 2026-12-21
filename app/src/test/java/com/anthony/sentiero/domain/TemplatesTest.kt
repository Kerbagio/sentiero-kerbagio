// JVM unit test for the domain rule templateFor: kind of hike and difficulty in, starting packing list out.
// It runs on the computer (no phone needed) because the rule is plain Kotlin with no Android code.
// Card: protects=difficulty decides the starting list exactly (CEO-2), and the winter and overnight lists
// have their own gear, no item twice, and names the forecast suggestions recognise (2.29); fails_when=an item,
// the count or the order changes, a list repeats an item, or the app suggests gear the list already has;
// no_claim=that a list is complete for a real trip
package com.anthony.sentiero.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TemplatesTest {

    private val base = listOf(
        "Water (2 L)", "Snacks", "Trail shoes", "Sun hat", "Sunglasses",
        "First-aid kit", "Phone + power bank", "ID + cash", "Small backpack", "Trash bag",
    )

    @Test
    fun eachDifficultyStartsWithTheRightNumberOfItems() {
        assertEquals(10, templateFor(Difficulty.EASY).size)
        assertEquals(12, templateFor(Difficulty.MODERATE).size)
        assertEquals(14, templateFor(Difficulty.HARD).size)
    }

    @Test
    fun everyDifficultyStartsWithTheBaseItemsInOrder() {
        for (difficulty in Difficulty.entries) {
            assertEquals(base, templateFor(difficulty).take(10))
        }
    }

    @Test
    fun extrasComeAfterTheBaseInOrder() {
        assertEquals(emptyList<String>(), templateFor(Difficulty.EASY).drop(10))
        assertEquals(listOf("Lunch", "Extra layer"), templateFor(Difficulty.MODERATE).drop(10))
        assertEquals(
            listOf("Lunch", "Extra layer", "Headlamp", "Trekking poles"),
            templateFor(Difficulty.HARD).drop(10),
        )
    }

    @Test
    fun winterAndOvernightHaveTheirOwnGearPlusTheDifficultyExtras() {
        val winter = Difficulty.entries.map { templateFor(it, StartingList.WINTER) }
        assertEquals(listOf(20, 22, 23), winter.map { it.size }) // Hard adds no second Headlamp
        assertTrue(winter[0].containsAll(listOf("Waterproof boots", "Gaiters", "Microspikes", "Gloves")))
        assertTrue(winter[0].none { it == "Trail shoes" || it == "Sun hat" })

        val overnight = Difficulty.entries.map { templateFor(it, StartingList.OVERNIGHT) }
        assertEquals(listOf(25, 27, 28), overnight.map { it.size })
        assertEquals(listOf("Tent", "Sleeping bag", "Sleeping pad"), overnight[0].take(3))
        assertEquals(listOf("Lunch", "Extra layer", "Trekking poles"), overnight[2].drop(25))
    }

    @Test
    fun noListRepeatsAnItem() {
        for (list in StartingList.entries) for (difficulty in Difficulty.entries) {
            val items = templateFor(difficulty, list)
            assertEquals(items.toSet().size, items.size)
        }
    }

    @Test
    fun theForecastDoesNotSuggestWhatTheListAlreadyHas() {
        val storm = DailyForecast(LocalDate.of(2027, 1, 9), minC = -3, maxC = 4, rainPct = 90, windKmh = 60, uv = 7)
        // Jackets, gloves and sunscreen are on the lists under names suggest() knows.
        assertEquals(listOf("Dry bag"), suggest(storm, templateFor(Difficulty.EASY, StartingList.WINTER)))
        assertEquals(listOf("Dry bag", "Gloves", "Sunscreen"), suggest(storm, templateFor(Difficulty.EASY, StartingList.OVERNIGHT)))
    }
}
