// State holder for the Journal feature that survives Activity configuration changes.
// Reads entries for the selected date from Room (EntriesRepo) when available and
// falls back to in-memory entries otherwise.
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ro.pub.cs.systems.traveljournal.db.DatabaseWrapper
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.db.toDomain
import ro.pub.cs.systems.traveljournal.db.toEntity
import ro.pub.cs.systems.traveljournal.db.toFetchedEntity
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
private val TIME_PATTERN = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")

// Converts Journal actions into immutable UI state and manages entry CRUD + selection.
@HiltViewModel
class JournalViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: JournalRepository = JournalRepository(),
    private val entriesRepo: EntriesRepo? = null,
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
                    val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    val entriesRepo = application?.let { DatabaseWrapper.getEntriesRepo(it) }
                    JournalViewModel(savedStateHandle, repository, entriesRepo)
                }
            }
    }

    private var allEntries: List<JournalEntry> = initialEntries()
    private var editingEntryId: String? = savedStateHandle[EDITOR_EDITING_ID_KEY]

    private val initialSelectedDate = restoredSelectedDate()
    private val _uiState = MutableStateFlow(
        createUiState(
            selectedDate = initialSelectedDate,
            editor = restoredEditor(initialSelectedDate),
        ),
    )

    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()
    private var entriesJob: Job? = null

    init {
        viewModelScope.launch {
            seedDefaultEntriesIfEmpty()
            saveRestorableState(_uiState.value)
            loadEntriesForDate(initialSelectedDate)
        }
    }

    private suspend fun seedDefaultEntriesIfEmpty() {
        withContext(Dispatchers.IO) {
            val currentEntries = entriesRepo?.getAllEntries()?.first()
            if (currentEntries?.isNotEmpty() == true) return@withContext

            val sampleEntries = initialEntries().map { it.toEntity() }
            sampleEntries.forEach { entry ->
                entriesRepo?.insertEntry(entry)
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
        _uiState.update {
            it.copy(
                selectedDate = date,
                entriesForSelectedDate = entriesFor(date),
                selectedEntryIds = emptySet(),
                syncMessage = null,
            )
        }
        loadEntriesForDate(date)
        saveRestorableState(_uiState.value)
    }

    // read entries for the selected date from the database when possible
    private fun loadEntriesForDate(date: String) {
        val repo = entriesRepo ?: return
        entriesJob?.cancel()
        entriesJob = viewModelScope.launch {
            repo.getEntriesForDate(date)
                .flowOn(Dispatchers.IO)
                .collect { entities ->
                    val dbEntries = entities.map { entity ->
                        JournalEntry(
                            id = entity.id,
                            date = entity.date,
                            title = entity.title,
                            content = entity.content,
                            location = entity.location,
                            time = entity.time,
                        )
                    }

                    allEntries = allEntries.filterNot { it.date == date } + dbEntries
                    if (_uiState.value.selectedDate == date) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                availableDates = availableDates(),
                                entriesForSelectedDate = dbEntries,
                                selectedEntryIds = currentState.selectedEntryIds.filter { id ->
                                    dbEntries.any { it.id == id }
                                }.toSet(),
                            )
                        }
                        saveRestorableState(_uiState.value)
                    }
                }
        }
    }

    private fun syncEntriesByDateToServer(date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, syncMessage = null) }

            val counts = withContext(Dispatchers.IO) {
                val entriesToPush = entriesRepo?.getEntriesForDate(date)?.first()
                    ?.filter { !it.synced }
                    ?.map { it.toDomain() }.orEmpty()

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
                        entriesRepo?.setSynced(entry.id)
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
        val target = allEntries.firstOrNull { it.id == entryId } ?: return
        editingEntryId = target.id
        _uiState.update { currentState ->
            currentState.copy(
                editor = JournalEditorUiState(
                    date = target.date,
                    title = target.title,
                    content = target.content,
                    location = target.location,
                    time = target.time,
                ),
            )
        }
    }

    private fun deleteSelectedEntries(entryIds: List<String>) {
        if (entryIds.isEmpty()) return
        val idsToDelete = entryIds.toSet()
        val entriesToRemove = allEntries.filter { it.id in idsToDelete }
        if (entriesToRemove.isEmpty()) return

        allEntries = allEntries.filterNot { it.id in idsToDelete }
        if (editingEntryId in idsToDelete) {
            editingEntryId = null
        }

        val currentSelectedDate = _uiState.value.selectedDate
        val dates = availableDates()
        val nextSelectedDate = when {
            entriesFor(currentSelectedDate).isNotEmpty() -> currentSelectedDate
            dates.isNotEmpty() -> dates.first()
            else -> DEFAULT_JOURNAL_DATE
        }

        _uiState.value = createUiState(
            selectedDate = nextSelectedDate,
            selectedEntryIds = emptySet(),
            editor = _uiState.value.editor,
        )

        viewModelScope.launch {
            entriesRepo?.let { repo ->
                withContext(Dispatchers.IO) {
                    entriesToRemove.forEach { entry ->
                        repo.deleteEntry(entry.toEntity())
                    }
                }
                loadEntriesForDate(nextSelectedDate)
            }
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

    // Validates input and either updates the selected entry or adds a new entry.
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
        )

        allEntries = if (isUpdate) {
            allEntries.map { if (it.id == targetId) savedEntry else it }
        } else {
            allEntries + savedEntry
        }

        editingEntryId = null
        _uiState.value = createUiState(
            selectedDate = savedEntry.date,
            selectedEntryIds = emptySet(),
            editor = null,
        )

        viewModelScope.launch {
            entriesRepo?.let { repo ->
                withContext(Dispatchers.IO) {
                    val entity = savedEntry.toEntity().copy(synced = false)
                    if (isUpdate) {
                        repo.updateEntry(entity)
                    } else {
                        repo.insertEntry(entity)
                    }
                }
                loadEntriesForDate(savedEntry.date)
            }
        }
    }

    private fun fetchEntriesForDate(date: String) {
        _uiState.update { it.copy(isSyncing = true, syncMessage = null) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.getEntriesByDate(date)
            }

            result.onSuccess { fetchedEntries ->
                val currentEntries: List<JournalEntry> = withContext(Dispatchers.IO) {
                    entriesRepo?.getEntriesForDate(date)?.first()?.map { it.toDomain() }.orEmpty()
                }

                val newlyFetchedEntries = fetchedEntries.filterNot { entry ->
                    currentEntries.any { it.id == entry.id }
                }

                if (newlyFetchedEntries.isNotEmpty()) {
                    entriesRepo?.let { repo ->
                        withContext(Dispatchers.IO) {
                            newlyFetchedEntries.forEach { entry ->
                                repo.insertEntry(entry.toFetchedEntity())
                            }
                        }
                    }
                }

                val message = when {
                    fetchedEntries.isEmpty() -> "No entries returned from server for $date"
                    newlyFetchedEntries.isEmpty() -> "Entries for $date are already in local database"
                    else -> "Fetched and saved ${newlyFetchedEntries.size} new entries for $date"
                }

                _uiState.value = createUiState(
                    selectedDate = date,
                    selectedEntryIds = emptySet(),
                    editor = _uiState.value.editor,
                    isSyncing = false,
                    syncMessage = message,
                )
                saveRestorableState(_uiState.value)
                loadEntriesForDate(date)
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

    private fun createUiState(
        selectedDate: String,
        selectedEntryIds: Set<String> = emptySet(),
        editor: JournalEditorUiState? = null,
        isSyncing: Boolean = false,
        syncMessage: String? = null,
    ): JournalUiState = JournalUiState(
        availableDates = availableDates(),
        selectedDate = selectedDate,
        entriesForSelectedDate = entriesFor(selectedDate),
        selectedEntryIds = selectedEntryIds,
        editor = editor,
        isSyncing = isSyncing,
        syncMessage = syncMessage,
    )

    private fun restoredSelectedDate(): String {
        val savedDate: String? = savedStateHandle[SELECTED_DATE_KEY]
        return savedDate?.takeIf { it.isNotBlank() }
            ?: availableDates().firstOrNull()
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
        savedStateHandle[EDITOR_EDITING_ID_KEY] = editingEntryId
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
