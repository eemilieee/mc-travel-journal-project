// State holder for the Journal feature that survives Activity configuration changes.
// Observes Room through EntriesRepo as the single source of truth for journal entries.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ro.pub.cs.systems.traveljournal.db.DatabaseWrapper
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.network.JournalRepository
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID
import javax.inject.Inject

private const val DEFAULT_JOURNAL_DATE = "2025-10-15"
private const val DEFAULT_JOURNAL_TIME = "12:00"
private const val MAX_TITLE_LENGTH = 100
private const val MAX_CONTENT_LENGTH = 4_000
private const val MAX_LOCATION_LENGTH = 200
private const val SELECTED_DATE_KEY = "selected_date"
private const val EDITOR_OPEN_KEY = "editor_open"
private const val EDITOR_EDITING_ID_KEY = "editor_editing_id"
private const val EDITOR_DATE_KEY = "editor_date"
private const val EDITOR_TITLE_KEY = "editor_title"
private const val EDITOR_CONTENT_KEY = "editor_content"
private const val EDITOR_LOCATION_KEY = "editor_location"
private const val EDITOR_TIME_KEY = "editor_time"
private const val EDITOR_MEDIA_URIS_KEY = "editor_media_uris"
private val TIME_PATTERN = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

// Converts Journal actions into immutable UI state backed by Room Flows.
@HiltViewModel
class JournalViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: JournalRepository = JournalRepository(),
    private val entriesRepo: EntriesRepo,
) : ViewModel() {
    companion object {
        fun Factory(repository: JournalRepository = JournalRepository()): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val savedStateHandle = createSavedStateHandle()
                    val application = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                    val entriesRepo = DatabaseWrapper.getEntriesRepo(application)
                    JournalViewModel(savedStateHandle, repository, entriesRepo)
                }
            }
    }

    private var editingEntryId: String? = savedStateHandle[EDITOR_EDITING_ID_KEY]
    private val selectedDate = savedStateHandle.getMutableStateFlow<String?>(SELECTED_DATE_KEY, null)
    private val initialSelectedDate = selectedDate.value ?: DEFAULT_JOURNAL_DATE
    private val _uiState = MutableStateFlow(
        JournalUiState(
            selectedDate = initialSelectedDate,
            editor = restoredEditor(initialSelectedDate),
        ),
    )

    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // Refresh the visible entries whenever the entries in Room or the selected date change.
            combine(entriesRepo.getAllEntries(), selectedDate) { entries, date -> entries to date }
                .collect { (entries, date) ->
                    val dates = entries.map(JournalEntry::date).distinct().sorted()
                    val activeDate = date?.takeIf { it.isNotBlank() } ?: dates.firstOrNull() ?: DEFAULT_JOURNAL_DATE
                    val visible = entries.filter { it.date == activeDate }

                    _uiState.update { state ->
                        state.copy(
                            availableDates = dates,
                            selectedDate = activeDate,
                            entriesForSelectedDate = visible,
                            selectedEntryIds = state.selectedEntryIds.intersect(visible.map { it.id }.toSet()),
                        )
                    }
                }
        }
    }

    // Receives every Journal interaction through one UDF entry point.
    fun onAction(action: JournalAction) {
        when (action) {
            is JournalAction.SelectDate -> onDateSelected(action.date)
            is JournalAction.ToggleEntrySelection -> toggleEntrySelection(action.entryId)
            is JournalAction.StartUpdateSelected -> startUpdateSelected(action.entryId)
            is JournalAction.DeleteSelectedEntries -> deleteSelectedEntries(action.entryIds)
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
            is JournalAction.FetchEntriesForDate -> fetchEntriesForDate(action.date)
            is JournalAction.SyncEntriesByDateToServer -> syncEntriesByDateToServer(action.date)
            JournalAction.SaveEntry -> saveEntry()
        }

        saveRestorableState(_uiState.value)
    }

    private fun onDateSelected(date: String) {
        selectedDate.value = date
        _uiState.update { it.copy(selectedEntryIds = emptySet(), syncMessage = null) }
    }

    private fun syncEntriesByDateToServer(date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncMessage = null) }

            val counts = withContext(Dispatchers.IO) {
                val entriesToPush = entriesRepo.getSyncableEntries().first()
                    .filter { it.date == date }

                if (entriesToPush.isEmpty()) {
                    return@withContext 0 to 0
                }

                var success = 0
                var failure = 0

                for (entry in entriesToPush) {
                    val getResult = repository.getEntry(entry.id)
                    val syncResult = getResult.fold(
                        onSuccess = { existing ->
                            if (existing == null) {
                                repository.saveEntry(entry)
                            } else {
                                repository.updateEntry(entry)
                            }
                        },
                        onFailure = { error ->
                            android.util.Log.e("JournalSync", "Failed for id=${entry.id}", error)
                            Result.failure(error)
                        }
                    )

                    if (syncResult.isSuccess) {
                        entriesRepo.setSynced(entry.id)
                        success++
                    } else {
                        failure++
                    }
                }

                success to failure
            }

            val successCount = counts.first
            val failureCount = counts.second

            val message = when {
                successCount == 0 && failureCount == 0 -> "No local entries to send for $date"
                failureCount == 0 -> "Sent $successCount entries for $date to the server"
                successCount == 0 -> "Failed to send $failureCount entries for $date to the server"
                else -> "Sent $successCount entries for $date ($failureCount failed)"
            }

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncMessage = message,
                )
            }
            saveRestorableState(_uiState.value)
        }
    }

    private fun toggleEntrySelection(entryId: String) {
        _uiState.update { currentState ->
            val updatedSelection = if (entryId in currentState.selectedEntryIds) {
                currentState.selectedEntryIds - entryId
            } else {
                currentState.selectedEntryIds + entryId
            }
            currentState.copy(selectedEntryIds = updatedSelection)
        }
    }

    private fun startUpdateSelected(entryId: String) {
        val target = _uiState.value.entriesForSelectedDate.firstOrNull { it.id == entryId } ?: return
        editingEntryId = target.id
        _uiState.update { currentState ->
            currentState.copy(
                editor = JournalEditorUiState(
                    date = target.date,
                    title = target.title,
                    content = target.content,
                    location = target.location,
                    time = target.time,
                    mediaUris = target.mediaUris,
                ),
            )
        }
    }

    private fun deleteSelectedEntries(entryIds: List<String>) {
        if (entryIds.isEmpty()) return
        val state = _uiState.value
        val idsToDelete = entryIds.toSet()
        val entriesToRemove = state.entriesForSelectedDate.filter { it.id in idsToDelete }
        if (entriesToRemove.isEmpty()) return

        if (editingEntryId in idsToDelete) {
            editingEntryId = null
        }

        viewModelScope.launch {
            entriesToRemove.forEach { entry ->
                entriesRepo.deleteEntry(entry)
            }
            if (_uiState.value.selectedDate == state.selectedDate &&
                entriesToRemove.size == state.entriesForSelectedDate.size
            ) {
                // Fall back to the earliest remaining date when this day is empty.
                selectedDate.value = null
            }
            _uiState.update { it.copy(syncMessage = null) }
        }
    }

    private fun openEditor() {
        editingEntryId = null
        _uiState.update { currentState ->
            currentState.copy(
                editor = JournalEditorUiState(date = currentState.selectedDate),
            )
        }
    }

    private fun dismissEditor() {
        editingEntryId = null
        _uiState.update { currentState -> currentState.copy(editor = null) }
    }

    private fun updateEditor(transform: JournalEditorUiState.() -> JournalEditorUiState) {
        _uiState.update { currentState ->
            val currentEditor = currentState.editor ?: return@update currentState
            currentState.copy(editor = currentEditor.transform())
        }
    }

    // Validates input and writes the entry to Room; Flow updates the visible list.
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

        val targetId = editingEntryId
        val isUpdate = targetId != null
        val savedEntry = JournalEntry(
            id = targetId ?: UUID.randomUUID().toString(),
            date = editor.date,
            title = editor.title,
            content = editor.content,
            location = editor.location,
            time = editor.time,
            mediaUris = editor.mediaUris,
        )

        viewModelScope.launch {
            if (isUpdate) {
                entriesRepo.updateEntry(savedEntry)
            } else {
                entriesRepo.insertEntry(savedEntry)
            }

            dismissEditor()
            onDateSelected(savedEntry.date)
            saveRestorableState(_uiState.value)
        }
    }

    private fun fetchEntriesForDate(date: String) {
        _uiState.update { it.copy(isSyncing = true, syncMessage = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.getEntriesByDate(date)
            }

            result.onSuccess { fetchedEntries ->
                val inserted = entriesRepo.saveFetchedEntries(fetchedEntries)
                val message = when {
                    fetchedEntries.isEmpty() -> "No entries returned from server for $date"
                    inserted == 0 -> "Entries for $date are already in local database"
                    else -> "Fetched and saved $inserted new entries for $date"
                }

                selectedDate.value = date
                _uiState.update {
                    it.copy(
                        selectedEntryIds = emptySet(),
                        isSyncing = false,
                        syncMessage = message,
                    )
                }
                saveRestorableState(_uiState.value)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        syncMessage = error.message ?: "Failed to fetch entries for $date",
                    )
                }
                saveRestorableState(_uiState.value)
            }
        }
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
            mediaUris = savedStateHandle.get<List<String>>(EDITOR_MEDIA_URIS_KEY).orEmpty(),
        )
    }

    private fun saveRestorableState(state: JournalUiState) {
        val editor = state.editor
        savedStateHandle[EDITOR_OPEN_KEY] = editor != null
        savedStateHandle[EDITOR_EDITING_ID_KEY] = editingEntryId
        savedStateHandle[EDITOR_DATE_KEY] = editor?.date
        savedStateHandle[EDITOR_TITLE_KEY] = editor?.title
        savedStateHandle[EDITOR_CONTENT_KEY] = editor?.content
        savedStateHandle[EDITOR_LOCATION_KEY] = editor?.location
        savedStateHandle[EDITOR_TIME_KEY] = editor?.time
        savedStateHandle[EDITOR_MEDIA_URIS_KEY] = editor?.mediaUris?.let { ArrayList(it) }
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
}
