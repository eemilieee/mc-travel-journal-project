// Local JVM tests for the Home ViewModel's currently static prototype state.
// More behavior-focused tests can be added when Home receives actions or live data.
package ro.pub.cs.systems.traveljournal.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Verifies that Home exposes the expected initial state without Android UI dependencies.
class HomeViewModelTest {
    @Test
    fun `initial state contains the prototype travel summary`() {
        val state = HomeViewModel().uiState.value

        assertEquals(14, state.travelSummary.totalTrips)
        assertEquals(9, state.travelSummary.totalCountries)
        assertEquals(3, state.travelSummary.recentTrips.size)
        assertTrue(state.travelSummary.recentTrips.isNotEmpty())
    }
}
