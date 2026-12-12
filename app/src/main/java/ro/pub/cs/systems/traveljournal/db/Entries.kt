package ro.pub.cs.systems.traveljournal.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import org.json.JSONArray
import ro.pub.cs.systems.traveljournal.model.JournalEntry

@Entity(tableName = "JournalInfo")
@TypeConverters(Converters::class)
data class JournalEntries(
    @PrimaryKey
    val id: String,
    val date: String,
    val title: String,
    val content: String,
    val location: String,
    val time: String,
    // file URIs/paths for photos or videos attached
    val mediaUris: List<String> = emptyList(),
    // whether the entry has been synced with the server
    // if true, it won't be sent there again
    val synced: Boolean = false
)

// needed for uploading the media files to the server and retrieving them from there
class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return JSONArray(value).toString()
    }

    @TypeConverter
    fun toStringList(value: String): List<String> {
        if (value.isBlank()) return emptyList()
        val array = JSONArray(value)
        return List(array.length()) { index -> array.getString(index) }
    }
}

// what is sent to the server
fun JournalEntries.toDomain(): JournalEntry = JournalEntry(
    id = id,
    date = date,
    title = title,
    content = content,
    location = location,
    time = time,
    mediaUris = mediaUris,
)

// what is newly stored in the database
fun JournalEntry.toEntity(synced: Boolean = false): JournalEntries = JournalEntries(
    id = id,
    date = date,
    title = title,
    content = content,
    location = location,
    time = time,
    mediaUris = mediaUris,
    synced = synced,
)

// what is fetched from the server
fun JournalEntry.toFetchedEntity(synced: Boolean = true): JournalEntries = JournalEntries(
    id = id,
    date = date,
    title = title,
    content = content,
    location = location,
    time = time,
    mediaUris = mediaUris,
    synced = synced,
)
