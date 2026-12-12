// Plain application model for one stored journal entry.
// Dates use YYYY-MM-DD and times use 24-hour HH:mm strings for simple API mapping.
package ro.pub.cs.systems.traveljournal.model

// Represents a complete journal entry with its stable client-generated identifier.
data class JournalEntry(
    val id: String,
    val date: String,
    val title: String,
    val content: String,
    val location: String,
    val time: String,
    val mediaUris: List<String> = emptyList(),
)

