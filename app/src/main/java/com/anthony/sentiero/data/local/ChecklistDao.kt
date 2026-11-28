// Data layer (Room): the SQL for packing items. setPacked writes the absolute value
// (true or false), never "flip it", so the last tap always wins.
package com.anthony.sentiero.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items WHERE trip_id = :tripId ORDER BY position ASC, id ASC")
    fun observeItems(tripId: String): Flow<List<ChecklistItemEntity>>

    @Insert
    suspend fun insertAll(items: List<ChecklistItemEntity>)

    @Query("UPDATE checklist_items SET is_packed = :packed WHERE id = :itemId")
    suspend fun setPacked(itemId: String, packed: Boolean)

    @Query("SELECT * FROM checklist_items WHERE id = :itemId")
    suspend fun getItem(itemId: String): ChecklistItemEntity?

    // One past the highest position; 0 when the list is empty.
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM checklist_items WHERE trip_id = :tripId")
    suspend fun nextPosition(tripId: String): Int

    @Insert
    suspend fun insert(item: ChecklistItemEntity)

    @Query("DELETE FROM checklist_items WHERE id = :itemId")
    suspend fun delete(itemId: String)

    @Query("SELECT * FROM checklist_items WHERE trip_id = :tripId ORDER BY position ASC, id ASC")
    suspend fun getItems(tripId: String): List<ChecklistItemEntity>

    @Query("UPDATE checklist_items SET forgotten = 0 WHERE trip_id = :tripId")
    suspend fun clearForgotten(tripId: String)

    /** ENG-R10: only rows added after the hike can be removed here, never template items. */
    @Query("DELETE FROM checklist_items WHERE trip_id = :tripId AND added_after_hike = 1 AND id IN (:ids)")
    suspend fun deleteAddedAfterHike(tripId: String, ids: List<String>)

    /** The journal's "Anything you forgot?" ticks (2.6). */
    @Query("UPDATE checklist_items SET forgotten = 1 WHERE trip_id = :tripId AND id IN (:ids)")
    suspend fun markForgotten(tripId: String, ids: List<String>)
}
