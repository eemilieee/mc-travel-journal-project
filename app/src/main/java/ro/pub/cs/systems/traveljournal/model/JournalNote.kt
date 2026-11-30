// Plain application model for a note recorded on a particular travel date.
// It can move between UI, ViewModels, and future data layers without Compose dependencies.
package ro.pub.cs.systems.traveljournal.model

// Holds the user-entered information displayed in the Journal feature.
data class JournalNote(
    val id: String,
    val date: String,
    val title: String,
    val content: String,
    val location: String,
    val time: String,
)
