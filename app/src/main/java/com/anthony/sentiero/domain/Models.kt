// Domain layer: plain Kotlin types the UI works with. No Android or Room imports here,
// so screens and ViewModels never depend on how the data is stored.
// The repository converts Room entities into these at its boundary.
package com.anthony.sentiero.domain

import java.time.Instant
import java.time.LocalDate

/** Room stores this enum as TEXT by its name (EASY, MODERATE, HARD). */
enum class Difficulty { EASY, MODERATE, HARD }

/** "Moderate" instead of "MODERATE", for showing on screen. */
val Difficulty.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

data class Hike(
    val id: String,
    val routeName: String,
    val date: LocalDate,
    val difficulty: Difficulty,
    val area: Area? = null, // null = no place picked, so no forecast
    val notes: String = "", // the trail journal, written at Mark as done (2.6)
    val completedAt: Instant? = null, // set by Mark as done (2.6); null = still upcoming
    val reminderOn: Boolean = false,  // the evening-before reminder (2.16)
)

/** Where the forecast is fetched for: a picked place's label and coordinates (Spec 2). */
data class Area(val label: String, val latitude: Double, val longitude: Double)

/** One row on the Upcoming list: the hike plus how much of its list is packed. */
data class HikeSummary(val hike: Hike, val packedCount: Int, val totalCount: Int)

/** Where a new hike's packing list comes from (2.9): one of the starting lists (2.29), or a copy of a past hike. */
sealed interface ListSource {
    data class Template(val list: StartingList = StartingList.DAY_HIKE) : ListSource
    data class LastHike(val tripId: String) : ListSource
}

/** What createHike did: the new id, and whether the last hike was gone so the template was used (T6). */
data class CreateResult(val id: String, val fellBackToTemplate: Boolean)

/** One row on the Completed list: the hike plus what it forgot (2.5). */
data class CompletedSummary(val hike: Hike, val totalCount: Int, val forgottenCount: Int, val firstForgotten: String?)

/** What the Mark-as-done sheet opens with: the saved notes and the list, in position order (2.6). */
data class JournalSource(val notes: String, val items: List<PackingItem>)

/** The sheet's edits, saved in one transaction: notes, forgotten ids, removed and added rows (2.6, 2.10). */
data class JournalDraft(
    val notes: String,
    val forgottenIds: Set<String>,
    val removedIds: Set<String> = emptySet(),
    val added: List<NewItem> = emptyList(),
)

/** A row added in the sheet ("+ Add something you forgot", 2.10); its id is made when it is added. */
data class NewItem(val id: String, val label: String, val forgotten: Boolean)

/** What the evening-before notification says (2.16). */
data class ReminderContent(val routeName: String, val itemsLeft: Int)

/** One row of a packing list. The flags are used from Spec 2 on (memory tag, journal). */
data class PackingItem(
    val id: String,
    val label: String,
    val isPacked: Boolean,
    val position: Int = 0,
    val forgotten: Boolean = false,
    val carriedOver: Boolean = false,
    val addedAfterHike: Boolean = false,
)
