package ro.pub.cs.systems.traveljournal.db

import kotlinx.coroutines.flow.Flow
import ro.pub.cs.systems.traveljournal.model.JournalEntry

// Exposes journal persistence using plain app models so Room types stay in the db layer.
interface EntriesRepo {
    fun getAllEntries(): Flow<List<JournalEntry>>
    fun getFilteredEntries(datePrefix: String, location: String = ""): Flow<List<JournalEntry>>
    fun getYears(): Flow<List<String>>
    fun getLocations(): Flow<List<String>>
    fun getSyncableEntries(): Flow<List<JournalEntry>>
    suspend fun setSynced(id: String)
    fun getEntriesForDate(date: String): Flow<List<JournalEntry>>
    fun getEntriesForLocation(location: String): Flow<List<JournalEntry>>
    suspend fun insertEntry(entry: JournalEntry)
    suspend fun saveFetchedEntries(entries: List<JournalEntry>): Int
    suspend fun deleteEntry(entry: JournalEntry): Int
    suspend fun updateEntry(entry: JournalEntry): Int
}
