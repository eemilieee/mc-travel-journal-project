package ro.pub.cs.systems.traveljournal.network

import ro.pub.cs.systems.traveljournal.model.JournalEntry
import javax.inject.Inject

class JournalRepository @Inject constructor (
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
            mediaUris = entry.mediaUris,
        )
        val response = api.createEntry(dto)
        JournalEntry(
            id = response.name,
            date = entry.date,
            title = entry.title,
            content = entry.content,
            location = entry.location,
            time = entry.time,
            mediaUris = entry.mediaUris,
        )
    }

    suspend fun updateEntry(entry: JournalEntry): Result<JournalEntry> = runCatching {
        val dto = JournalEntryDto(
            id = entry.id,
            date = entry.date,
            title = entry.title,
            content = entry.content,
            location = entry.location,
            time = entry.time,
            mediaUris = entry.mediaUris,
            )

        val response = api.updateEntry(entryId = entry.id, entry = dto)

        JournalEntry(
            id = response.id ?: entry.id,
            date = entry.date,
            title = entry.title,
            content = entry.content,
            location = entry.location,
            time = entry.time,
            mediaUris = entry.mediaUris,
        )
    }

    suspend fun getEntry(id: String): Result<JournalEntry?> = runCatching {
        val response: JournalEntryDto? = api.getEntry(id)
        val entryId = response?.id?.takeIf { it.isNotBlank() } ?: return@runCatching null

        JournalEntry(
            id = entryId,
            date = response.date,
            title = response.title,
            content = response.content,
            location = response.location,
            time = response.time,
            mediaUris = response.mediaUris,
        )
    }

    suspend fun getEntriesByDate(date: String): Result<List<JournalEntry>> = runCatching {
        val response: Map<String, JournalEntryDto>? = api.getEntriesByDate(date = "\"$date\"")
        val dtos: List<JournalEntryDto> = response?.values?.toList().orEmpty()

        dtos.mapNotNull { dto ->
            val id = dto.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            JournalEntry(
                id = id,
                date = dto.date.ifBlank { date },
                title = dto.title,
                content = dto.content,
                location = dto.location,
                time = dto.time,
                mediaUris = dto.mediaUris,
            )
        }
    }
}
