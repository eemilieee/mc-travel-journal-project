// Plain application model for one trip shown by the Home feature.
// Keeping it outside Compose lets future ViewModels and data sources use the same shape.
package ro.pub.cs.systems.traveljournal.model

// Holds the descriptive and media-summary information displayed for a trip.
data class Trip(
    val id: String,
    val title: String,
    val location: String,
    val country: String,
    val date: String,
    val photosCount: Int,
    val videosCount: Int,
    val notesSummary: String,
)
