// App entry point: Android creates this Application object before any screen, and it
// lives as long as the process. That makes it the right owner for the AppContainer.
// Registered in AndroidManifest.xml with android:name=".SentieroApp".
package com.anthony.sentiero

import android.app.Application
import com.anthony.sentiero.reminder.createReminderChannel
import org.maplibre.android.MapLibre

class SentieroApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createReminderChannel(this) // a channel must exist before the first notification (2.16)
        MapLibre.getInstance(this) // must run before any map view is created (2.18)
    }
}
