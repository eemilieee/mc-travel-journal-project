// Immutable descriptions of the Journal screen and its add-entry editor.
// JournalViewModel replaces these values rather than mutating UI-owned state.
package ro.pub.cs.systems.traveljournal.ui.journal

import ro.pub.cs.systems.traveljournal.model.JournalEntry

// Contains exactly the journal information currently needed by the visible screen.
data class JournalUiState(
    val availableDates: List<String> = emptyList(),
    val selectedDate: String = "",
    val entriesForSelectedDate: List<JournalEntry> = emptyList(),
    val editor: JournalEditorUiState? = null,
    val selectedEntryIds: Set<String> = emptySet(),
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val isDatePickerOpen: Boolean = false
)

// Holds the add-entry fields; a null editor in JournalUiState means the dialog is closed.
data class JournalEditorUiState(
    val date: String = "",
    val dateError: String? = null,
    val title: String = "",
    val content: String = "",
    val location: String = "",
    val time: String = "12:00",
    val mediaUris: List<String> = emptyList(),
    val timeError: String? = null,
    val titleError: String? = null,
    val contentError: String? = null,
)
