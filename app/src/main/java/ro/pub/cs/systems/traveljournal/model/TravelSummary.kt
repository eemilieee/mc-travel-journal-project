// Plain application model for the statistics displayed on the Home screen.
// It groups summary totals and recent trips without depending on Android UI classes.
package ro.pub.cs.systems.traveljournal.model

// Represents the complete travel overview currently rendered by HomeScreen.
data class TravelSummary(
    val totalTrips: Int,
    val totalCountries: Int,
    val totalPhotos: Int,
    val totalVideos: Int,
    val mostVisitedCountries: List<String>,
    val topPlaces: List<String>,
    val recentTrips: List<Trip>,
)
