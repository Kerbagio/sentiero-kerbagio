// Data layer (Room): the SQL for the trips table. Reads return Flow, so Room re-emits
// automatically whenever the tables change; writes are suspend functions.
// Only RoomTripRepository calls this; ViewModels never touch DAOs.
package com.anthony.sentiero.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import com.anthony.sentiero.domain.Difficulty
import java.time.Instant
import java.time.LocalDate

/** A completed trip plus its item and forgotten counts, filled by one query (2.5). */
data class CompletedSummaryRow(
    @Embedded val trip: TripEntity,
    val totalCount: Int,
    val forgottenCount: Int,
    val firstForgotten: String?,
)

/** A trip plus its packed / total counts, filled by one JOIN query. */
data class HikeSummaryRow(
    @Embedded val trip: TripEntity,
    val packedCount: Int,
    val totalCount: Int,
)

@Dao
interface TripDao {
    // One query for the whole list (no extra query per row).
    @Query(
        """
        SELECT t.*, COALESCE(SUM(i.is_packed), 0) AS packedCount, COUNT(i.id) AS totalCount
        FROM trips t LEFT JOIN checklist_items i ON i.trip_id = t.id
        WHERE t.completed_at IS NULL
        GROUP BY t.id
        ORDER BY t.date ASC, t.route_name ASC
        """
    )
    fun observeUpcoming(): Flow<List<HikeSummaryRow>>

    // Completed, newest hike date first; the same date: the one marked done last first (rules 2, 3).
    // firstForgotten is a sub-select, so the whole list is still one query (ENG-R14).
    @Query(
        """
        SELECT t.*, COUNT(i.id) AS totalCount, COALESCE(SUM(i.forgotten), 0) AS forgottenCount,
               (SELECT f.label FROM checklist_items f WHERE f.trip_id = t.id AND f.forgotten = 1
                ORDER BY f.position ASC, f.id ASC LIMIT 1) AS firstForgotten
        FROM trips t LEFT JOIN checklist_items i ON i.trip_id = t.id
        WHERE t.completed_at IS NOT NULL
        GROUP BY t.id
        ORDER BY t.date DESC, t.completed_at DESC
        """
    )
    fun observeCompleted(): Flow<List<CompletedSummaryRow>>

    @Query("SELECT * FROM trips WHERE id = :id")
    fun observeTrip(id: String): Flow<TripEntity?>

    @Insert
    suspend fun insertTrip(trip: TripEntity)

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getTrip(id: String): TripEntity?

    @Query("UPDATE trips SET notes = :notes WHERE id = :id")
    suspend fun setNotes(id: String, notes: String)

    /** Decision 6: Mark as done also turns the reminder off (2.16). */
    @Query("UPDATE trips SET reminder_on = :on WHERE id = :id")
    suspend fun setReminderOn(id: String, on: Boolean)

    /** Its checklist items go too: the foreign key is ON DELETE CASCADE (2.7). */
    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTrip(id: String)

    /** Mark as done (2.6) sets it; Undo and Move back clear it. */
    @Query("UPDATE trips SET completed_at = :at WHERE id = :id")
    suspend fun setCompletedAt(id: String, at: Instant?)

    /** The three area columns are always written together (Add area, 2.4). */
    @Query("UPDATE trips SET area_label = :label, latitude = :lat, longitude = :lon WHERE id = :id")
    suspend fun setArea(id: String, label: String?, lat: Double?, lon: Double?)

    /** Edit hike (2.14): the details only, never the list. A null area clears all three columns. */
    @Query(
        """UPDATE trips SET route_name = :routeName, date = :date, difficulty = :difficulty,
           area_label = :label, latitude = :lat, longitude = :lon WHERE id = :id"""
    )
    suspend fun updateDetails(
        id: String, routeName: String, date: LocalDate, difficulty: Difficulty,
        label: String?, lat: Double?, lon: Double?,
    )
}
