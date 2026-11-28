// UI layer (component): the memory tag from DESIGN.md, the one place the blaze colour appears.
// It marks what the app remembered for you ("Forgot", "Forgot: Headlamp +2 more"), so it is
// shared by the Completed list and the journal, and later by the next hike's list (2.9).
package com.anthony.sentiero.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.anthony.sentiero.ui.theme.Blaze
import com.anthony.sentiero.ui.theme.BlazeDark

@Composable
fun MemoryTag(text: String, modifier: Modifier = Modifier) {
    // DESIGN.md: blaze is not a Material role, so it is picked here by light or dark theme.
    val blaze = if (isSystemInDarkTheme()) BlazeDark else Blaze
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .background(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Box(Modifier.size(8.dp).background(blaze, CircleShape))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    }
}
