// Defines every meaningful user action that the Journal UI can send upward.
// A future JournalViewModel will handle these actions and produce a new JournalUiState.
package ro.pub.cs.systems.traveljournal.ui.journal

// Keeps the UI-to-ViewModel communication explicit and limited to known journal actions.
sealed interface JournalAction {
    data class SelectDate(val date: String) : JournalAction

    data object OpenEditor : JournalAction

    data object DismissEditor : JournalAction

    data class ChangeEditorDate(val date: String) : JournalAction

    data class ChangeTitle(val title: String) : JournalAction

    data class ChangeContent(val content: String) : JournalAction

    data class ChangeLocation(val location: String) : JournalAction

    data class ChangeTime(val time: String) : JournalAction

    data object SaveNote : JournalAction
}
