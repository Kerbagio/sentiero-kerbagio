// UI layer (navigation): the app's destinations as typed routes. @Serializable lets
// Navigation Compose turn each one into a route string, so arguments like the hike id
// are checked by the compiler instead of being typed into strings by hand.
package com.anthony.sentiero.ui.nav

import androidx.navigation.NavController
import kotlinx.serialization.Serializable

@Serializable
object Upcoming

@Serializable
object Completed // 2.5: the trail journal

@Serializable
object Landmarks // 2.18: the "Map" tab

/** editId stays unused until "Edit hike" (P3); landmarkId is the spot to fill in, from the map (2.18). */
@Serializable
data class HikeForm(val editId: String? = null, val landmarkId: String? = null)

/** The flags come from Save (2.9): play the arrival tint, or say the last hike was gone. */
@Serializable
data class HikeDetail(val id: String, val fromLastHike: Boolean = false, val fellBackToBasics: Boolean = false)

/**
 * Switches tabs like a bottom bar should: one copy of each tab, Upcoming at the root, and each
 * tab's scroll position kept. Back from another tab therefore returns to Upcoming.
 */
fun NavController.openTab(tab: Any) = navigate(tab) {
    popUpTo<Upcoming> { saveState = true }
    launchSingleTop = true
    restoreState = true
}
