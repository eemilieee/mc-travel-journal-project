package ro.pub.cs.systems.traveljournal.ui

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.model.JournalEntry

// Simple in-memory repository used only by unit tests.
class MockRepo(val entriesFlow: MutableStateFlow<List<JournalEntry>>) : EntriesRepo {

    override fun getAllEntries(): Flow<List<JournalEntry>> = entriesFlow

    override fun getYears() = entriesFlow.map { entries ->
        entries.map { it.date.take(4) }.distinct().sortedDescending()
    }

    override fun getLocations() = entriesFlow.map { entries ->
        entries.map { it.location.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    override fun getFilteredEntries(datePrefix: String, location: String) = entriesFlow.map { entries ->
        entries.filter {
            it.date.startsWith(datePrefix) && (location.isEmpty() || it.location.trim().equals(location, true))
        }.sortedWith(compareByDescending<JournalEntry> { it.date }.thenByDescending { it.time })
    }

    override suspend fun insertEntry(entry: JournalEntry) {
        entriesFlow.value += entry
    }

    override suspend fun deleteEntry(entry: JournalEntry): Int {
        val before = entriesFlow.value.size
        entriesFlow.value = entriesFlow.value.filterNot { it.id == entry.id }
        return before - entriesFlow.value.size
    }

    override suspend fun updateEntry(entry: JournalEntry): Int = error("Unexpected update")
    override fun getEntriesForDate(date: String) = error("Unexpected date query")
    override fun getEntriesForLocation(location: String) = error("Unexpected location query")
    override fun getSyncableEntries() = error("Unexpected sync query")
    override suspend fun setSynced(id: String) = error("Unexpected sync")
    override suspend fun saveFetchedEntries(entries: List<JournalEntry>): Int = error("Unexpected fetch")
}
