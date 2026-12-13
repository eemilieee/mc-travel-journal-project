// Immutable description of everything the Home screen needs to render.
// HomeViewModel exposes this state instead of the UI receiving raw data directly.
package ro.pub.cs.systems.traveljournal.ui.home

import ro.pub.cs.systems.traveljournal.model.TravelSummary

// Wraps the Home feature's data in one value that can flow from ViewModel to UI.
data class HomeUiState(
    val travelSummary: TravelSummary,
    val years: List<String> = emptyList(),
    val datePrefix: String = "",
)
