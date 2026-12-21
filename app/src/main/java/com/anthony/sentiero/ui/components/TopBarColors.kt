// UI layer (component): the deep cedar top bar from DESIGN.md, as one color set.
// Every screen draws its own TopAppBar (different titles and buttons), so the colors they
// share live here: change them once and all five screens follow.
package com.anthony.sentiero.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun sentieroTopBarColors(): TopAppBarColors {
    val scheme = MaterialTheme.colorScheme
    // Ask the theme on screen, not the phone: the two can differ once the app has its own setting (2.21).
    val dark = scheme.surface.luminance() < 0.5f
    // In dark, primary is a pale green meant for text and buttons, so the bar uses primaryContainer.
    val bar = if (dark) scheme.primaryContainer else scheme.primary
    val onBar = if (dark) scheme.onPrimaryContainer else scheme.onPrimary
    return TopAppBarDefaults.topAppBarColors(
        containerColor = bar,
        scrolledContainerColor = bar,
        navigationIconContentColor = onBar,
        titleContentColor = onBar,
        actionIconContentColor = onBar,
    )
}
