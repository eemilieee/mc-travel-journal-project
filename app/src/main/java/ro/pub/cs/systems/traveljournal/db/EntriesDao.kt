package ro.pub.cs.systems.traveljournal.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntriesDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: JournalEntries)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntries(entries: List<JournalEntries>): List<Long>

    @Query("SELECT * FROM JournalInfo")
    fun getAllEntries(): Flow<List<JournalEntries>>

    @Query("SELECT * FROM JournalInfo where synced = 0")
    fun getSyncableEntries(): Flow<List<JournalEntries>>

    @Query("UPDATE JournalInfo SET synced = 1 WHERE id = :id")
    suspend fun setSynced(id: String)

    @Query("SELECT * FROM JournalInfo WHERE date = :date")
    fun getEntriesForDate(date: String): Flow<List<JournalEntries>>

    @Query("SELECT * FROM JournalInfo WHERE location = :location")
    fun getEntriesForLocation(location: String): Flow<List<JournalEntries>>

    @Delete
    suspend fun deleteEntry(entry: JournalEntries): Int

    @Update
    suspend fun updateEntry(entry: JournalEntries): Int
}
