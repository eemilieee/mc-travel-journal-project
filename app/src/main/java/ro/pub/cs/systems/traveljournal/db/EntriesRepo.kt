package ro.pub.cs.systems.traveljournal.db

import kotlinx.coroutines.flow.Flow

interface EntriesRepo {
    fun getAllEntries(): Flow<List<JournalEntries>>
    fun getSyncableEntries(): Flow<List<JournalEntries>>
    suspend fun setSynced(id: String)
    fun getEntriesForDate(date: String): Flow<List<JournalEntries>>
    fun getEntriesForLocation(location: String): Flow<List<JournalEntries>>
    suspend fun insertEntry(entry: JournalEntries)
    suspend fun deleteEntry(toEntity: JournalEntries): Int
    suspend fun updateEntry(toEntity: JournalEntries): Int
}