package ro.pub.cs.systems.traveljournal.network

import ro.pub.cs.systems.traveljournal.model.JournalEntry

class JournalRepository(
    private val api: JournalAPI = RetrofitInstance.journalApi,
) {
    suspend fun saveEntry(entry: JournalEntry): Result<JournalEntry> = runCatching {
        val dto = JournalEntryDto(
            id = entry.id,
            date = entry.date,
            title = entry.title,
            content = entry.content,
            location = entry.location,
            time = entry.time,
        )
        val response = api.createEntry(dto)
        JournalEntry(
            id = response.name,
            date = entry.date,
            title = entry.title,
            content = entry.content,
            location = entry.location,
            time = entry.time,
        )
    }
}
