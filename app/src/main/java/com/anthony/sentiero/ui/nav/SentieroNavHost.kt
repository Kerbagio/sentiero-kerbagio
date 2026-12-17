// UI layer (navigation): the map of screens and how to move between them. Screens only
// receive callbacks like onOpenHike(id); this file decides what those callbacks do,
// so no screen needs to know about the NavController.
// Back uses navigateUp(), never popBackStack(): a fast double tap on popBackStack()
// would also remove Upcoming and leave a blank screen.
package com.anthony.sentiero.ui.nav

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.anthony.sentiero.ui.completed.CompletedScreen
import com.anthony.sentiero.ui.completed.CompletedViewModel
import com.anthony.sentiero.ui.detail.HikeDetailScreen
import com.anthony.sentiero.ui.detail.HikeDetailViewModel
import com.anthony.sentiero.ui.form.HikeFormScreen
import com.anthony.sentiero.ui.form.HikeFormViewModel
import com.anthony.sentiero.ui.map.TrailMapScreen
import com.anthony.sentiero.ui.map.TrailMapViewModel
import com.anthony.sentiero.ui.upcoming.UpcomingScreen
import com.anthony.sentiero.ui.upcoming.UpcomingViewModel

@Composable
fun SentieroNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Upcoming) {
        composable<Upcoming> {
            UpcomingScreen(
                viewModel = viewModel(factory = UpcomingViewModel.Factory),
                onNewHike = { navController.navigate(HikeForm()) },
                onOpenHike = { id -> navController.navigate(HikeDetail(id)) },
                bottomBar = { SentieroBottomBar(navController) },
            )
        }
        composable<TrailMap> {
            TrailMapScreen(
                viewModel = viewModel(factory = TrailMapViewModel.Factory),
                onPlanHike = { trailId -> navController.navigate(HikeForm(trailId = trailId)) },
                bottomBar = { SentieroBottomBar(navController) },
            )
        }
        composable<Completed> {
            CompletedScreen(
                viewModel = viewModel(factory = CompletedViewModel.Factory),
                onOpenHike = { id -> navController.navigate(HikeDetail(id)) },
                onGoToUpcoming = { navController.openTab(Upcoming) },
                bottomBar = { SentieroBottomBar(navController) },
            )
        }
        composable<HikeForm> { entry ->
            val route = entry.toRoute<HikeForm>()
            HikeFormScreen(
                viewModel = viewModel(factory = HikeFormViewModel.factory(route.trailId, route.editId)),
                onBack = { navController.navigateUp() },
                onSaved = { saved ->
                    if (route.editId != null) {
                        // Edit hike (2.14): back to the hike's detail, which Room has already updated.
                        navController.navigateUp()
                    } else {
                        // Open the new hike and remove the form, so Back goes to Upcoming (or the Map tab).
                        navController.navigate(HikeDetail(saved.id, saved.fromLastHike, saved.fellBackToBasics)) {
                            popUpTo<HikeForm> { inclusive = true }
                        }
                    }
                },
            )
        }
        composable<HikeDetail> { entry ->
            val route = entry.toRoute<HikeDetail>()
            HikeDetailScreen(
                viewModel = viewModel(factory = HikeDetailViewModel.factory(route.id)),
                onBack = { navController.navigateUp() },
                // A new entry on top, so Back returns to the hike that showed the note.
                onOpenHike = { id -> navController.navigate(HikeDetail(id)) },
                onEditHike = { navController.navigate(HikeForm(editId = route.id)) },
                fromLastHike = route.fromLastHike,
                fellBackToBasics = route.fellBackToBasics,
            )
        }
    }
}
