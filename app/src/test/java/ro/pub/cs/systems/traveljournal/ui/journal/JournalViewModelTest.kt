// Local JVM tests for Journal ViewModel actions and immutable state transitions.
// They exercise application logic without launching Compose, an Activity, or an emulator.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ro.pub.cs.systems.traveljournal.ui.MockRepo
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.network.JournalRepository
import java.util.UUID

// Covers the main UDF loop: action in, predictable JournalUiState out.
@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }
    @Test
    fun `initial state shows the complete journal newest first`() {
        val state = createViewModel().uiState.value

        assertEquals(listOf("2025", "2024"), state.years)
        assertNull(state.selectedDate)
        assertEquals(listOf("2", "1", "3", "4"), state.entries.map { it.id })
        assertNull(state.editor)
    }

    @Test
    fun `select date shows only entries from that date`() {
        val viewModel = createViewModel()

        viewModel.onAction(JournalAction.SelectDate("2025-10-15"))

        val state = viewModel.uiState.value
        assertEquals("2025-10-15", state.selectedDate)
        assertEquals(2, state.entries.size)
        assertTrue(state.entries.all { it.date == "2025-10-15" })
    }

    @Test
    fun `deleting the last entry on a selected day leaves that day empty`() {
        val viewModel = createViewModel()
        viewModel.onAction(JournalAction.SelectDate("2025-06-10"))
        viewModel.onAction(JournalAction.DeleteSelectedEntries(listOf("3")))

        val state = viewModel.uiState.value
        assertEquals("2025-06-10", state.selectedDate)
        assertTrue(state.entries.isEmpty())
        viewModel.onAction(JournalAction.SelectDate(""))
        assertEquals(3, viewModel.uiState.value.entries.size)
    }

    @Test
    fun `month and location filters work together`() {
        val viewModel = createViewModel()
        viewModel.onAction(JournalAction.SelectDate("2025-10"))
        viewModel.onAction(JournalAction.SelectLocation("Rome, Italy"))
        assertTrue(viewModel.uiState.value.entries.isEmpty())

        viewModel.onAction(JournalAction.SelectDate("2025"))
        assertEquals("Colosseum tour", viewModel.uiState.value.entries.single().title)
        viewModel.onAction(JournalAction.SelectLocation(""))
        assertEquals(3, viewModel.uiState.value.entries.size)
    }

    @Test
    fun `open edit and dismiss actions update editor state`() {
        val viewModel = createViewModel()

        viewModel.onAction(JournalAction.OpenEditor)
        viewModel.onAction(JournalAction.ChangeTitle("Draft title"))
        viewModel.onAction(JournalAction.ChangeContent("Draft content"))

        val openEditor = viewModel.uiState.value.editor
        assertNotNull(openEditor)
        assertEquals("Draft title", openEditor?.title)
        assertEquals("Draft content", openEditor?.content)

        viewModel.onAction(JournalAction.DismissEditor)

        assertNull(viewModel.uiState.value.editor)
    }

    @Test
    fun `save with invalid fields keeps editor open and exposes errors`() {
        val viewModel = createViewModel()
        viewModel.onAction(JournalAction.OpenEditor)
        viewModel.onAction(JournalAction.ChangeEditorDate("2025-02-30"))
        viewModel.onAction(JournalAction.ChangeTime("25:70"))

        viewModel.onAction(JournalAction.SaveEntry)

        val editor = viewModel.uiState.value.editor
        assertNotNull(editor)
        assertEquals("Use YYYY-MM-DD", editor?.dateError)
        assertEquals("Use 24-hour HH:mm", editor?.timeError)
        assertEquals("Title is required", editor?.titleError)
        assertEquals("Content is required", editor?.contentError)
    }

    @Test
    fun `saving an entry keeps the full history visible`() {
        val viewModel = createViewModel()
        viewModel.onAction(JournalAction.OpenEditor)
        viewModel.onAction(JournalAction.ChangeEditorDate("2026-12-05"))
        viewModel.onAction(JournalAction.ChangeTitle("Christmas market"))
        viewModel.onAction(JournalAction.ChangeContent("Evening visit"))
        viewModel.onAction(JournalAction.ChangeLocation("Bucharest, Romania"))
        viewModel.onAction(JournalAction.ChangeTime("18:30"))

        viewModel.onAction(JournalAction.SaveEntry)

        val state = viewModel.uiState.value
        val entry = state.entries.first()
        assertNull(state.editor)
        assertNull(state.selectedDate)
        assertEquals("2026-12-05", entry.date)
        assertTrue("2026" in state.years)
        assertEquals("Christmas market", entry.title)
        assertEquals("Evening visit", entry.content)
        assertEquals("Bucharest, Romania", entry.location)
        assertEquals("18:30", entry.time)
        UUID.fromString(entry.id)
    }

    @Test
    fun `editor actions limit values stored in saved state`() {
        val viewModel = createViewModel()
        viewModel.onAction(JournalAction.OpenEditor)

        viewModel.onAction(JournalAction.ChangeEditorDate("123456789012345"))
        viewModel.onAction(JournalAction.ChangeTitle("T".repeat(150)))
        viewModel.onAction(JournalAction.ChangeContent("C".repeat(5_000)))
        viewModel.onAction(JournalAction.ChangeLocation("L".repeat(250)))
        viewModel.onAction(JournalAction.ChangeTime("12:345678"))

        val editor = viewModel.uiState.value.editor
        assertNotNull(editor)
        assertEquals(10, editor?.date?.length)
        assertEquals(100, editor?.title?.length)
        assertEquals(4_000, editor?.content?.length)
        assertEquals(200, editor?.location?.length)
        assertEquals(5, editor?.time?.length)
    }

    @Test
    fun `saved state restores selected date and unfinished editor`() {
        val savedStateHandle = SavedStateHandle(
            mapOf(
                "selected_date" to "2025-06-10",
                "editor_open" to true,
                "editor_date" to "2026-01-15",
                "editor_title" to "Restored title",
                "editor_content" to "Restored content",
                "editor_location" to "Cluj-Napoca, Romania",
                "editor_time" to "14:20",
            ),
        )

        val state = createViewModel(savedStateHandle).uiState.value
        val editor = state.editor
        assertEquals("2025-06-10", state.selectedDate)
        assertNotNull(editor)
        assertEquals("2026-01-15", editor?.date)
        assertEquals("Restored title", editor?.title)
        assertEquals("Restored content", editor?.content)
        assertEquals("Cluj-Napoca, Romania", editor?.location)
        assertEquals("14:20", editor?.time)
        assertFalse(editor?.titleError != null)
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()): JournalViewModel =
        JournalViewModel(savedStateHandle, JournalRepository(), MockRepo(MutableStateFlow(sampleEntries())))

    private fun sampleEntries(): List<JournalEntry> = listOf(
        JournalEntry("1", "2025-10-15", "Visiting Kinkaku-ji", "The Golden Pavilion looked stunning in the morning light. Lots of tourists but totally worth it.", "Kyoto, Japan", "09:30"),
        JournalEntry("2", "2025-10-15", "Arashiyama Bamboo Grove", "Walked through the towering bamboo stalks. Peaceful morning stroll.", "Kyoto, Japan", "15:15"),
        JournalEntry("3", "2025-06-10", "Colosseum tour", "Stepping back in time to ancient Rome. The scale is breathtaking.", "Rome, Italy", "10:00"),
        JournalEntry("4", "2024-08-20", "Oia sunset", "Watched the world-famous Santorini sunset from the castle ruins.", "Santorini, Greece", "19:45"),
    )
}
