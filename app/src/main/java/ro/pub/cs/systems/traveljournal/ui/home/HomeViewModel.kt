// State holder for the Home feature that survives Activity configuration changes.
// It currently owns prototype data and will later receive data through a repository.
package ro.pub.cs.systems.traveljournal.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ro.pub.cs.systems.traveljournal.model.TravelSummary
import ro.pub.cs.systems.traveljournal.model.Trip

// Exposes Home state as read-only so only this ViewModel can replace it.
class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(
        HomeUiState(
            travelSummary = TravelSummary(
                totalTrips = 14,
                totalCountries = 9,
                totalPhotos = 412,
                totalVideos = 38,
                mostVisitedCountries = listOf("Italy", "France", "Japan", "Greece"),
                topPlaces = listOf("Rome", "Paris", "Kyoto", "Santorini"),
                recentTrips = listOf(
                    Trip("1", "Autumn in Kyoto", "Kyoto", "Japan", "Oct 2025", 85, 7, "Temples, autumn foliage, and traditional tea houses."),
                    Trip("2", "Roman holiday", "Rome", "Italy", "Jun 2025", 120, 10, "Colosseum, Vatican City, and amazing pasta."),
                    Trip("3", "Greek island hopping", "Santorini", "Greece", "Aug 2024", 95, 12, "Sunset views in Oia and volcanic beaches."),
                ),
            ),
        ),
    )

    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
}
