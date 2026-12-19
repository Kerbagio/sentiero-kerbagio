// Background work: WorkManager runs this the evening before a hike, even if the app is closed.
// It only decides whether to notify: the repository says if the reminder still makes sense, and
// Notifications.kt builds the message. Nothing here touches the UI or the DAOs.
package com.anthony.sentiero.reminder

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.anthony.sentiero.SentieroApp

class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val hikeId = inputData.getString(KEY_HIKE_ID) ?: return Result.failure()
        val repository = (applicationContext as SentieroApp).container.tripRepository

        // Ask again now: the hike may have changed since the job was scheduled.
        val content = repository.reminderContent(hikeId)
        when {
            content == null -> Log.i(REMINDER_TAG, "skip $hikeId: gone, done, off or not tomorrow")
            !canNotify(applicationContext) -> Log.i(REMINDER_TAG, "skip $hikeId: notifications off")
            else -> {
                showHikeReminder(applicationContext, hikeId, content)
                Log.i(REMINDER_TAG, "shown $hikeId")
            }
        }
        // A skip is a success too: trying again later would only bring the reminder too late.
        return Result.success()
    }

    companion object {
        const val KEY_HIKE_ID = "hikeId"
    }
}
