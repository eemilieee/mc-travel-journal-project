// Immutable descriptions of the Journal screen and its add-note editor.
// A future JournalViewModel will replace these values rather than mutating UI-owned state.
package ro.pub.cs.systems.traveljournal.ui.journal

import ro.pub.cs.systems.traveljournal.model.JournalNote

// Contains exactly the journal information currently needed by the visible screen.
data class JournalUiState(
    val availableDates: List<String> = emptyList(),
    val selectedDate: String = "",
    val notesForSelectedDate: List<JournalNote> = emptyList(),
    val editor: JournalEditorUiState? = null,
)

// Holds the add-note form fields; a null editor in JournalUiState means the dialog is closed.
data class JournalEditorUiState(
    val date: String = "",
    val title: String = "",
    val content: String = "",
    val location: String = "",
    val time: String = "12:00 AM",
    val titleError: String? = null,
    val contentError: String? = null,
)
