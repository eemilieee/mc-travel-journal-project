// State holder for the Journal feature that survives Activity configuration changes.
// It owns prototype notes and converts JournalAction values into new immutable UI states.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ro.pub.cs.systems.traveljournal.model.JournalNote
import java.util.UUID

private const val DEFAULT_JOURNAL_DATE = "2025-10-15"

// Keeps journal data and state changes outside Compose while exposing only read-only state.
class JournalViewModel : ViewModel() {
    private var allNotes: List<JournalNote> = initialNotes()

    private val initialSelectedDate = availableDates().firstOrNull() ?: DEFAULT_JOURNAL_DATE
    private val _uiState = MutableStateFlow(createUiState(initialSelectedDate))

    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    // Receives every Journal interaction through one UDF entry point.
    fun onAction(action: JournalAction) {
        when (action) {
            is JournalAction.SelectDate -> selectDate(action.date)
            JournalAction.OpenEditor -> openEditor()
            JournalAction.DismissEditor -> dismissEditor()
            is JournalAction.ChangeEditorDate -> updateEditor { copy(date = action.date) }
            is JournalAction.ChangeTitle -> updateEditor {
                copy(title = action.title, titleError = null)
            }
            is JournalAction.ChangeContent -> updateEditor {
                copy(content = action.content, contentError = null)
            }
            is JournalAction.ChangeLocation -> updateEditor { copy(location = action.location) }
            is JournalAction.ChangeTime -> updateEditor { copy(time = action.time) }
            JournalAction.SaveNote -> saveNote()
        }
    }

    // Changes the selected date and emits only the notes belonging to that date.
    private fun selectDate(date: String) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedDate = date,
                notesForSelectedDate = notesFor(date),
            )
        }
    }

    // Opens a fresh editor pre-filled with the currently selected date.
    private fun openEditor() {
        _uiState.update { currentState ->
            currentState.copy(
                editor = JournalEditorUiState(date = currentState.selectedDate),
            )
        }
    }

    // Closes the editor and discards its unfinished values.
    private fun dismissEditor() {
        _uiState.update { currentState -> currentState.copy(editor = null) }
    }

    // Applies one immutable change to the editor when it is open.
    private fun updateEditor(transform: JournalEditorUiState.() -> JournalEditorUiState) {
        _uiState.update { currentState ->
            val currentEditor = currentState.editor ?: return@update currentState
            currentState.copy(editor = currentEditor.transform())
        }
    }

    // Validates the editor, adds a new note, and emits the refreshed journal state.
    private fun saveNote() {
        val editor = _uiState.value.editor ?: return
        val titleError = if (editor.title.isBlank()) "Title is required" else null
        val contentError = if (editor.content.isBlank()) "Content is required" else null

        if (titleError != null || contentError != null) {
            _uiState.update { currentState ->
                currentState.copy(
                    editor = editor.copy(
                        titleError = titleError,
                        contentError = contentError,
                    ),
                )
            }
            return
        }

        val newNote = JournalNote(
            id = UUID.randomUUID().toString(),
            date = editor.date,
            title = editor.title,
            content = editor.content,
            location = editor.location,
            time = editor.time,
        )
        allNotes = allNotes + newNote
        _uiState.value = createUiState(selectedDate = newNote.date)
    }

    // Builds the complete render state from the ViewModel's current note collection.
    private fun createUiState(selectedDate: String): JournalUiState = JournalUiState(
        availableDates = availableDates(),
        selectedDate = selectedDate,
        notesForSelectedDate = notesFor(selectedDate),
    )

    private fun availableDates(): List<String> = allNotes
        .map(JournalNote::date)
        .distinct()
        .sorted()

    private fun notesFor(date: String): List<JournalNote> = allNotes.filter { it.date == date }

    private companion object {
        // Supplies the temporary prototype notes until a repository owns application data.
        fun initialNotes(): List<JournalNote> = listOf(
            JournalNote("1", "2025-10-15", "Visiting Kinkaku-ji", "The Golden Pavilion looked stunning in the morning light. Lots of tourists but totally worth it.", "Kyoto, Japan", "09:30 AM"),
            JournalNote("2", "2025-10-15", "Arashiyama Bamboo Grove", "Walked through the towering bamboo stalks. Peaceful morning stroll.", "Kyoto, Japan", "03:15 PM"),
            JournalNote("3", "2025-06-10", "Colosseum tour", "Stepping back in time to ancient Rome. The scale is breathtaking.", "Rome, Italy", "10:00 AM"),
            JournalNote("4", "2024-08-20", "Oia sunset", "Watched the world-famous Santorini sunset from the castle ruins.", "Santorini, Greece", "07:45 PM"),
        )
    }
}
