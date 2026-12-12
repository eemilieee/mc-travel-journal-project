package ro.pub.cs.systems.traveljournal.network

import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import javax.inject.Inject

class JournalRepository @Inject constructor (
    private val api: JournalAPI = RetrofitInstance.journalApi,
    private val json: Json = RetrofitInstance.json,
) {
    private fun JournalEntry.toDto(): JournalEntryDto = JournalEntryDto(
        id = id,
        date = date,
        title = title,
        content = content,
        location = location,
        time = time,
        mediaUris = mediaUris,
    )

    suspend fun saveEntry(entry: JournalEntry): Result<JournalEntry> = runCatching {
        require(entry.id.isNotBlank()) { "Entry id must not be blank" }

        val response: JournalEntryDto = api.createEntry(
            entryId = entry.id,
            entry = entry.toDto(),
        )

        val resolvedId = response.id?.takeIf { it.isNotBlank() } ?: entry.id

        JournalEntry(
            id = resolvedId,
            date = response.date.ifBlank { entry.date },
            title = response.title,
            content = response.content,
            location = response.location,
            time = response.time,
            mediaUris = response.mediaUris,
        )
    }

    suspend fun updateEntry(entry: JournalEntry): Result<JournalEntry> = runCatching {
        require(entry.id.isNotBlank()) { "Entry id must not be blank" }

        val response: JournalEntryDto = api.updateEntry(
            entryId = entry.id,
            entry = entry.toDto(),
        )

        val resolvedId = response.id?.takeIf { it.isNotBlank() } ?: entry.id

        JournalEntry(
            id = resolvedId,
            date = response.date.ifBlank { entry.date },
            title = response.title,
            content = response.content,
            location = response.location,
            time = response.time,
            mediaUris = response.mediaUris,
        )
    }

    suspend fun getEntry(id: String): Result<JournalEntry?> = runCatching {
        require(id.isNotBlank()) { "Entry id must not be blank" }

        val responseBody: ResponseBody = api.getEntry(id)
        val rawJson = responseBody.string().trim()
        if (rawJson.isEmpty() || rawJson == "null") {
            return@runCatching null
        }

        val dto = json.decodeFromString<JournalEntryDto>(rawJson)
        val resolvedId = dto.id?.takeIf { it.isNotBlank() } ?: id

        JournalEntry(
            id = resolvedId,
            date = dto.date,
            title = dto.title,
            content = dto.content,
            location = dto.location,
            time = dto.time,
            mediaUris = dto.mediaUris,
        )
    }

    suspend fun getEntriesByDate(date: String): Result<List<JournalEntry>> = runCatching {
        val responseBody: ResponseBody = api.getEntriesByDate(date = "\"$date\"")
        val rawJson = responseBody.string().trim()
        if (rawJson.isEmpty() || rawJson == "null") {
            return@runCatching emptyList()
        }

        val entriesMap = json.decodeFromString<Map<String, JournalEntryDto>>(rawJson)

        entriesMap.map { (firebaseKey, dto) ->
            val resolvedId = firebaseKey.takeIf { it.isNotBlank() }
                ?: dto.id?.takeIf { it.isNotBlank() }
                ?: error("Failed to parse entry for date $date: missing id")

            JournalEntry(
                id = resolvedId,
                date = dto.date.ifBlank { date },
                title = dto.title,
                content = dto.content,
                location = dto.location,
                time = dto.time,
                mediaUris = dto.mediaUris,
            )
        }
    }

    suspend fun getEntries(): Result<List<JournalEntry>> = runCatching {
        val responseBody: ResponseBody = api.getEntries()
        val rawJson = responseBody.string().trim()
        if (rawJson.isEmpty() || rawJson == "null") {
            return@runCatching emptyList()
        }

        val entriesMap = json.decodeFromString<Map<String, JournalEntryDto>>(rawJson)

        entriesMap.map { (firebaseKey, dto) ->
            val resolvedId = firebaseKey.takeIf { it.isNotBlank() }
                ?: dto.id?.takeIf { it.isNotBlank() }
                ?: error("Failed to parse entry: missing id")

            JournalEntry(
                id = resolvedId,
                date = dto.date,
                title = dto.title,
                content = dto.content,
                location = dto.location,
                time = dto.time,
                mediaUris = dto.mediaUris,
            )
        }
    }
}
