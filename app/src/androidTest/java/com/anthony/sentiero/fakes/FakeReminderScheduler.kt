// Test double for ReminderScheduler: records the calls instead of using WorkManager, so the
// repository tests can check that every change to a hike also updates its reminder (ENG-R6).
package com.anthony.sentiero.fakes

import com.anthony.sentiero.reminder.ReminderScheduler
import java.time.ZonedDateTime

class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableListOf<Pair<String, ZonedDateTime>>()
    val cancelled = mutableListOf<String>()

    override fun schedule(hikeId: String, fireAt: ZonedDateTime) { scheduled += hikeId to fireAt }
    override fun cancel(hikeId: String) { cancelled += hikeId }
}
