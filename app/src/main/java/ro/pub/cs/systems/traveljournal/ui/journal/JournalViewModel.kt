// State holder for the Journal feature that survives Activity configuration changes.
// It temporarily owns prototype entries until a later milestone introduces data injection.
// SavedStateHandle restores only small workflow values after process recreation.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.network.JournalRepository
import ro.pub.cs.systems.traveljournal.ui.journal.JournalViewModel.Companion.initialEntries
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

private const val DEFAULT_JOURNAL_DATE = "2025-10-15"
private const val DEFAULT_JOURNAL_TIME = "12:00"
private const val MAX_TITLE_LENGTH = 100
private const val MAX_CONTENT_LENGTH = 4_000
private const val MAX_LOCATION_LENGTH = 200
private const val SELECTED_DATE_KEY = "selected_date"
private const val EDITOR_OPEN_KEY = "editor_open"
private const val EDITOR_DATE_KEY = "editor_date"
private const val EDITOR_TITLE_KEY = "editor_title"
private const val EDITOR_CONTENT_KEY = "editor_content"
private const val EDITOR_LOCATION_KEY = "editor_location"
private const val EDITOR_TIME_KEY = "editor_time"
private val TIME_PATTERN = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

// Converts Journal actions into immutable UI state and manages temporary entry data.
class JournalViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: JournalRepository = JournalRepository(),
) : ViewModel() {
    companion object {
        fun initialEntries(): List<JournalEntry> = listOf(
            JournalEntry("1", "2025-10-15", "Visiting Kinkaku-ji", "The Golden Pavilion looked stunning in the morning light. Lots of tourists but totally worth it.", "Kyoto, Japan", "09:30"),
            JournalEntry("2", "2025-10-15", "Arashiyama Bamboo Grove", "Walked through the towering bamboo stalks. Peaceful morning stroll.", "Kyoto, Japan", "15:15"),
            JournalEntry("3", "2025-06-10", "Colosseum tour", "Stepping back in time to ancient Rome. The scale is breathtaking.", "Rome, Italy", "10:00"),
            JournalEntry("4", "2024-08-20", "Oia sunset", "Watched the world-famous Santorini sunset from the castle ruins.", "Santorini, Greece", "19:45"),
        )

        fun Factory(repository: JournalRepository = JournalRepository()): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val savedStateHandle = createSavedStateHandle()
                    JournalViewModel(savedStateHandle, repository)
                }
            }
    }

    private var allEntries: List<JournalEntry> = initialEntries()

    private val initialSelectedDate = restoredSelectedDate()
    private val _uiState = MutableStateFlow(
        createUiState(
            selectedDate = initialSelectedDate,
            editor = restoredEditor(initialSelectedDate),
        ),
    )

    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    init {
        saveRestorableState(_uiState.value)
    }

    // Receives every Journal interaction through one UDF entry point.
    fun onAction(action: JournalAction) {
        when (action) {
            is JournalAction.SelectDate -> selectDate(action.date)
            JournalAction.OpenEditor -> openEditor()
            JournalAction.DismissEditor -> dismissEditor()
            is JournalAction.ChangeEditorDate -> updateEditor {
                copy(date = action.date.take(10), dateError = null)
            }
            is JournalAction.ChangeTitle -> updateEditor {
                copy(title = action.title.take(MAX_TITLE_LENGTH), titleError = null)
            }
            is JournalAction.ChangeContent -> updateEditor {
                copy(content = action.content.take(MAX_CONTENT_LENGTH), contentError = null)
            }
            is JournalAction.ChangeLocation -> updateEditor {
                copy(location = action.location.take(MAX_LOCATION_LENGTH))
            }
            is JournalAction.ChangeTime -> updateEditor {
                copy(time = action.time.take(5), timeError = null)
            }
            JournalAction.SaveEntry -> saveEntry()
        }

        saveRestorableState(_uiState.value)
    }

    private fun selectDate(date: String) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedDate = date,
                entriesForSelectedDate = entriesFor(date),
            )
        }
    }

    private fun openEditor() {
        _uiState.update { currentState ->
            currentState.copy(
                editor = JournalEditorUiState(date = currentState.selectedDate),
            )
        }
    }

    private fun dismissEditor() {
        _uiState.update { currentState -> currentState.copy(editor = null) }
    }

    private fun updateEditor(transform: JournalEditorUiState.() -> JournalEditorUiState) {
        _uiState.update { currentState ->
            val currentEditor = currentState.editor ?: return@update currentState
            currentState.copy(editor = currentEditor.transform())
        }
    }

    // Validates input and adds a new temporary in-memory entry.
    private fun saveEntry() {
        val editor = _uiState.value.editor ?: return
        val dateError = validateDate(editor.date)
        val timeError = validateTime(editor.time)
        val titleError = if (editor.title.isBlank()) "Title is required" else null
        val contentError = if (editor.content.isBlank()) "Content is required" else null

        if (dateError != null || timeError != null || titleError != null || contentError != null) {
            _uiState.update { currentState ->
                currentState.copy(
                    editor = editor.copy(
                        dateError = dateError,
                        timeError = timeError,
                        titleError = titleError,
                        contentError = contentError,
                    ),
                )
            }
            return
        }

        val newEntry = JournalEntry(
            id = UUID.randomUUID().toString(),
            date = editor.date,
            title = editor.title,
            content = editor.content,
            location = editor.location,
            time = editor.time,
        )

        viewModelScope.launch {
            val result = repository.saveEntry(newEntry)
            val entryToSave = result.getOrDefault(newEntry)
            allEntries = allEntries + entryToSave
            _uiState.value = createUiState(selectedDate = entryToSave.date)
        }
    }

    private fun createUiState(
        selectedDate: String,
        editor: JournalEditorUiState? = null,
    ): JournalUiState = JournalUiState(
        availableDates = availableDates(),
        selectedDate = selectedDate,
        entriesForSelectedDate = entriesFor(selectedDate),
        editor = editor,
    )

    private fun restoredSelectedDate(): String {
        val availableDates = availableDates()
        val savedDate: String? = savedStateHandle[SELECTED_DATE_KEY]
        return savedDate?.takeIf { it in availableDates }
            ?: availableDates.firstOrNull()
            ?: DEFAULT_JOURNAL_DATE
    }

    private fun restoredEditor(selectedDate: String): JournalEditorUiState? {
        val wasEditorOpen: Boolean = savedStateHandle[EDITOR_OPEN_KEY] ?: false
        if (!wasEditorOpen) return null

        return JournalEditorUiState(
            date = savedStateHandle[EDITOR_DATE_KEY] ?: selectedDate,
            title = savedStateHandle[EDITOR_TITLE_KEY] ?: "",
            content = savedStateHandle[EDITOR_CONTENT_KEY] ?: "",
            location = savedStateHandle[EDITOR_LOCATION_KEY] ?: "",
            time = savedStateHandle[EDITOR_TIME_KEY] ?: DEFAULT_JOURNAL_TIME,
        )
    }

    private fun saveRestorableState(state: JournalUiState) {
        val editor = state.editor
        savedStateHandle[SELECTED_DATE_KEY] = state.selectedDate
        savedStateHandle[EDITOR_OPEN_KEY] = editor != null
        savedStateHandle[EDITOR_DATE_KEY] = editor?.date
        savedStateHandle[EDITOR_TITLE_KEY] = editor?.title
        savedStateHandle[EDITOR_CONTENT_KEY] = editor?.content
        savedStateHandle[EDITOR_LOCATION_KEY] = editor?.location
        savedStateHandle[EDITOR_TIME_KEY] = editor?.time
    }

    private fun validateDate(date: String): String? {
        if (date.isBlank()) return "Date is required"
        return try {
            LocalDate.parse(date)
            null
        } catch (_: DateTimeParseException) {
            "Use YYYY-MM-DD"
        }
    }

    private fun validateTime(time: String): String? = when {
        time.isBlank() -> "Time is required"
        !TIME_PATTERN.matches(time) -> "Use 24-hour HH:mm"
        else -> null
    }

    private fun availableDates(): List<String> = allEntries
        .map(JournalEntry::date)
        .distinct()
        .sorted()

    private fun entriesFor(date: String): List<JournalEntry> =
        allEntries.filter { it.date == date }
}
