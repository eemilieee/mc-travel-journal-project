// Defines every meaningful user action that the Journal UI can send upward.
// JournalViewModel handles these actions and produces a new JournalUiState.
package ro.pub.cs.systems.traveljournal.ui.journal

// Keeps the UI-to-ViewModel communication explicit and limited to known journal actions.
sealed interface JournalAction {
    data class SelectDate(val datePrefix: String) : JournalAction

    data class SelectLocation(val location: String) : JournalAction

    data object OpenEditor : JournalAction

    data object DismissEditor : JournalAction

    data class ChangeEditorDate(val date: String) : JournalAction

    data class ChangeTitle(val title: String) : JournalAction

    data class ChangeContent(val content: String) : JournalAction

    data class ChangeLocation(val location: String) : JournalAction

    data class ChangeTime(val time: String) : JournalAction

    data class ToggleEntrySelection(val entryId: String) : JournalAction

    data class StartUpdateSelected(val entryId: String) : JournalAction

    data class DeleteSelectedEntries(val entryIds: List<String>) : JournalAction

    data object SaveEntry : JournalAction

    data class FetchEntriesForDate(val date: String) : JournalAction

    data class SyncEntriesByDateToServer(val date: String) : JournalAction
}
