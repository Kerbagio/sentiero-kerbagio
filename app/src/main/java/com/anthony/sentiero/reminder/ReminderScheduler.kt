// Background work: asks WorkManager to run ReminderWorker the evening before a hike. WorkManager
// keeps the request on disk, so it survives closing the app and restarting the phone.
// It is an interface so the repository's tests can use a fake that only records the calls.
package com.anthony.sentiero.reminder

import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime

interface ReminderScheduler {
    fun schedule(hikeId: String, fireAt: ZonedDateTime)
    fun cancel(hikeId: String)
}

class WorkManagerReminderScheduler(
    private val workManager: WorkManager,
    private val clock: Clock,
) : ReminderScheduler {

    /** WorkManager may run it a little late to save battery, so the app only promises "around 18:00" (CEO-5). */
    override fun schedule(hikeId: String, fireAt: ZonedDateTime) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(Duration.between(ZonedDateTime.now(clock), fireAt))
            .setInputData(workDataOf(ReminderWorker.KEY_HIKE_ID to hikeId))
            .addTag("reminder")
            .build()
        // One job per hike. REPLACE, not KEEP: after a date edit the old time is wrong.
        workManager.enqueueUniqueWork(workName(hikeId), ExistingWorkPolicy.REPLACE, request)
        Log.i(REMINDER_TAG, "scheduled $hikeId for $fireAt")
    }

    /** Does nothing if this hike has no job. */
    override fun cancel(hikeId: String) {
        workManager.cancelUniqueWork(workName(hikeId))
        Log.i(REMINDER_TAG, "cancelled $hikeId")
    }

    private fun workName(hikeId: String) = "reminder-$hikeId"
}

const val REMINDER_TAG = "Sentiero/Reminder"
