package com.skar.worklog.data

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    // Ordered by the `timestamp` index (rowid is its implicit tail), so pages are read straight
    // off the index without sorting the table.
    @Query(
        """
        SELECT * FROM entries
        WHERE timestamp >= :from AND timestamp < :to
          AND (:withLocation = 0 OR latitude IS NOT NULL)
        ORDER BY timestamp DESC, id DESC
        """
    )
    fun paged(from: Long, to: Long, withLocation: Boolean): PagingSource<Int, Entry>

    @Query(
        """
        SELECT entries.* FROM entries
        JOIN entries_fts ON entries.id = entries_fts.rowid
        WHERE entries_fts MATCH :match
          AND entries.timestamp >= :from AND entries.timestamp < :to
          AND (:withLocation = 0 OR entries.latitude IS NOT NULL)
        ORDER BY entries.timestamp DESC, entries.id DESC
        """
    )
    fun pagedMatching(match: String, from: Long, to: Long, withLocation: Boolean): PagingSource<Int, Entry>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun get(id: Long): Entry?

    @Insert
    suspend fun insert(entry: Entry): Long

    @Update
    suspend fun update(entry: Entry)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE entries SET latitude = :latitude, longitude = :longitude, accuracy = :accuracy WHERE id = :id")
    suspend fun setLocation(id: Long, latitude: Double, longitude: Double, accuracy: Float?)

    /** Tasks not yet ended, oldest first. Room re-emits only when `entries` is written. */
    @Query("SELECT * FROM entries WHERE running = 1 ORDER BY timestamp ASC, id ASC")
    fun runningTasks(): Flow<List<Entry>>

    @Query("UPDATE entries SET running = 0, endTimestamp = :at WHERE id = :id AND running = 1")
    suspend fun endTask(id: Long, at: Long)

    @Query("UPDATE entries SET running = 1, endTimestamp = NULL WHERE id = :id")
    suspend fun reopenTask(id: Long)
}
