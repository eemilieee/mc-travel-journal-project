package ro.pub.cs.systems.traveljournal.db

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import javax.inject.Inject

// Bridges Room DAO operations to JournalEntry app models while managing sync state.
class EntriesRepoImpl @Inject constructor(private val entriesDao: EntriesDao) : EntriesRepo {
    override fun getAllEntries(): Flow<List<JournalEntry>> {
        return entriesDao.getAllEntries().map { entities -> entities.map { it.toDomain() } }
    }

    override fun getFilteredEntries(datePrefix: String, location: String): Flow<List<JournalEntry>> =
        entriesDao.getFilteredEntries(datePrefix, location).map { rows -> rows.map { it.toDomain() } }

    override fun getYears() = entriesDao.getYears()

    override fun getLocations() = entriesDao.getLocations()

    override fun getSyncableEntries(): Flow<List<JournalEntry>> {
        return entriesDao.getSyncableEntries().map { entities -> entities.map { it.toDomain() } }
    }

    override suspend fun setSynced(id: String) {
        entriesDao.setSynced(id)
    }

    override fun getEntriesForDate(date: String): Flow<List<JournalEntry>> {
        return entriesDao.getEntriesForDate(date).map { entities -> entities.map { it.toDomain() } }
    }

    override fun getEntriesForLocation(location: String): Flow<List<JournalEntry>> {
        return entriesDao.getEntriesForLocation(location).map { entities -> entities.map { it.toDomain() } }
    }

    // Local creations are marked unsynced so background sync uploads them.
    override suspend fun insertEntry(entry: JournalEntry) {
        entriesDao.insertEntry(entry.toEntity(synced = false))
    }

    override suspend fun saveFetchedEntries(entries: List<JournalEntry>): Int {
        val rowIds = entriesDao.insertEntries(entries.map { it.toFetchedEntity() })
        // Room returns -1 for each existing ID skipped by IGNORE.
        return rowIds.count { it != -1L }
    }

    override suspend fun deleteEntry(entry: JournalEntry): Int {
        return entriesDao.deleteEntry(entry.toEntity())
    }

    // Local edits reset synced to false so the updated entry is backed up again.
    override suspend fun updateEntry(entry: JournalEntry): Int {
        return entriesDao.updateEntry(entry.toEntity(synced = false))
    }
}
