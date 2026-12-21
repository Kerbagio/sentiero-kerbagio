// UI entry point: the single Activity. It only sets the theme and hands control to
// the navigation graph; every screen is a composable inside SentieroNavHost.
package com.anthony.sentiero

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.anthony.sentiero.ui.nav.SentieroNavHost
import com.anthony.sentiero.ui.theme.SentieroTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The top bar behind the status bar is deep green in both themes, so its icons are always white.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            SentieroTheme {
                SentieroNavHost()
            }
        }
    }
}
