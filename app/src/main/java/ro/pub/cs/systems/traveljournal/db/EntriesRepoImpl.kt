package ro.pub.cs.systems.traveljournal.db

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class EntriesRepoImpl @Inject constructor (private val ingredientsDao: EntriesDao): EntriesRepo {
    override fun getAllEntries(): Flow<List<JournalEntries>> {
        return ingredientsDao.getAllEntries()
    }

    override fun getSyncableEntries(): Flow<List<JournalEntries>> {
        return ingredientsDao.getSyncableEntries()
    }

    override suspend fun setSynced(id: String) {
        ingredientsDao.setSynced(id)
    }

    override fun getEntriesForDate(date: String): Flow<List<JournalEntries>> {
        return ingredientsDao.getEntriesForDate(date)
    }

    override fun getEntriesForLocation(location: String): Flow<List<JournalEntries>> {
        return ingredientsDao.getEntriesForLocation(location)
    }

    override suspend fun insertEntry(entry: JournalEntries) {
        ingredientsDao.insertEntry(entry)
    }

    override suspend fun deleteEntry(toEntity: JournalEntries): Int {
        return ingredientsDao.deleteEntry(toEntity)
    }

    override suspend fun updateEntry(toEntity: JournalEntries): Int {
        return ingredientsDao.updateEntry(toEntity)
    }
}
