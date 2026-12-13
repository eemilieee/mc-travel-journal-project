package ro.pub.cs.systems.traveljournal.ui.home

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.ui.MockRepo

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `home follows journal additions edits and deletions`() = runTest {
        val entries = MutableStateFlow(emptyList<JournalEntry>())
        val viewModel = HomeViewModel(MockRepo(entries))
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
        assertEquals(0, viewModel.uiState.value.travelSummary.totalTrips)

        val entry = JournalEntry("1", "2026-12-12", "Offline test", "Notes", "Bucharest", "12:00")
        entries.value = listOf(entry)
        runCurrent()
        val saved = viewModel.uiState.value.travelSummary
        assertEquals(1, saved.totalTrips)
        assertEquals("Offline test", saved.recentTrips.single().title)
        assertEquals(listOf("Bucharest"), saved.topPlaces)
        assertEquals(0, saved.totalCountries)

        entries.value = listOf(entry.copy(title = "Edited", location = "Bucharest, Romania"))
        runCurrent()
        val edited = viewModel.uiState.value.travelSummary
        assertEquals("Edited", edited.recentTrips.single().title)
        assertEquals(1, edited.totalCountries)

        entries.value = emptyList()
        runCurrent()
        val empty = viewModel.uiState.value.travelSummary
        assertEquals(0, empty.totalTrips)
        assertTrue(empty.recentTrips.isEmpty())
        assertTrue(empty.topPlaces.isEmpty())
    }

    @Test
    fun `totals include all entries while the latest three are ordered by date and time`() = runTest {
        val entries = MutableStateFlow(
            listOf(
                JournalEntry("1", "2025-01-01", "Walk", "Notes", "Rome, Italy", "21:00", listOf("photo.JPG")),
                JournalEntry("2", "2026-12-12", "Lunch", "Notes", "Paris, France", "12:00"),
                JournalEntry("3", "2026-12-12", "Evening", "Notes", "", "17:00", listOf("clip.mp4?x=1")),
                JournalEntry("4", "2026-12-11", "Visit", "Notes", "Rome, italy", "10:00"),
            ),
        )
        val viewModel = HomeViewModel(MockRepo(entries))
        backgroundScope.launch { viewModel.uiState.collect() }
        runCurrent()
        val summary = viewModel.uiState.value.travelSummary
        assertEquals(4, summary.totalTrips)
        assertEquals(2, summary.totalCountries)
        assertEquals(1, summary.totalPhotos)
        assertEquals(1, summary.totalVideos)
        assertEquals(listOf("Rome", "Paris"), summary.topPlaces)
        assertEquals(listOf("3", "2", "4"), summary.recentTrips.map { it.id })

        viewModel.selectPeriod("2025-01")
        runCurrent()
        val filtered = viewModel.uiState.value
        assertEquals(listOf("2026", "2025"), filtered.years)
        assertEquals(1, filtered.travelSummary.totalTrips)
        assertEquals(0, filtered.travelSummary.totalVideos)
        assertEquals("Walk", filtered.travelSummary.recentTrips.single().title)
    }
}
