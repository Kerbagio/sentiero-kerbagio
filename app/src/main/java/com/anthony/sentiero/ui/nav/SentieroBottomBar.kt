// UI layer (navigation): the bottom tab bar shown on the Upcoming, Map and Completed screens.
// It lives with the navigation code because it reads and changes the back stack; each tab
// screen puts it in its own Scaffold, so there are no nested Scaffolds.
package com.anthony.sentiero.ui.nav

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import com.anthony.sentiero.R

@Composable
fun SentieroBottomBar(navController: NavController) {
    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    // DESIGN.md: surface-container bar, secondary-container indicator.
    val colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.secondaryContainer)

    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        NavigationBarItem(
            selected = destination?.hasRoute<Upcoming>() == true,
            onClick = { navController.openTab(Upcoming) },
            icon = { Icon(painterResource(R.drawable.ic_hiking), contentDescription = null) },
            label = { Text(stringResource(R.string.tab_upcoming)) },
            colors = colors,
        )
        NavigationBarItem(
            selected = destination?.hasRoute<Landmarks>() == true,
            onClick = { navController.openTab(Landmarks) },
            icon = { Icon(painterResource(R.drawable.ic_map), contentDescription = null) },
            label = { Text(stringResource(R.string.tab_map)) },
            colors = colors,
        )
        NavigationBarItem(
            selected = destination?.hasRoute<Completed>() == true,
            onClick = { navController.openTab(Completed) },
            icon = { Icon(painterResource(R.drawable.ic_menu_book), contentDescription = null) },
            label = { Text(stringResource(R.string.tab_completed)) },
            colors = colors,
        )
    }
}
