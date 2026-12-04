package app.cashbook.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries WHERE timestamp >= :start AND timestamp < :end ORDER BY timestamp DESC")
    fun entriesBetween(start: Long, end: Long): Flow<List<Entry>>

    /** Cash in hand across all time: cash in minus expenses. */
    @Query("SELECT COALESCE(SUM(CASE WHEN type = 'CASH_IN' THEN amountMinor ELSE -amountMinor END), 0) FROM entries")
    fun balance(): Flow<Long>

    @Upsert
    suspend fun upsert(entry: Entry)

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun findById(id: Long): Entry?

    /** Inserts a new entry and returns its id. */
    @Insert
    suspend fun insert(entry: Entry): Long

    @Delete
    suspend fun delete(entry: Entry)
}
