// Stateless Compose UI for selecting a travel date, reading notes, and editing a note.
// It renders JournalUiState and reports every interaction through JournalAction.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.traveljournal.model.JournalNote

@Composable
// Renders journal state and sends user actions upward without changing state directly.
fun JournalNotesScreen(
    uiState: JournalUiState,
    onAction: (JournalAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Calendar date selection",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.availableDates) { date ->
                FilterChip(
                    selected = date == uiState.selectedDate,
                    onClick = { onAction(JournalAction.SelectDate(date)) },
                    label = { Text(date) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Notes for ${uiState.selectedDate}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Button(onClick = { onAction(JournalAction.OpenEditor) }) {
                Icon(Icons.Default.Add, contentDescription = "Add note")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add note")
            }
        }

        if (uiState.notesForSelectedDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No notes recorded for this date.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.notesForSelectedDate) { note ->
                    NoteCard(note = note)
                }
            }
        }
    }

    uiState.editor?.let { editor ->
        AddNoteDialog(
            editor = editor,
            onAction = onAction,
        )
    }
}

@Composable
// Displays one journal note with its time, location, and written content.
private fun NoteCard(note: JournalNote) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = note.time,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = note.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
// Renders the editor state and reports field changes, save, or dismissal as actions.
private fun AddNoteDialog(
    editor: JournalEditorUiState,
    onAction: (JournalAction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onAction(JournalAction.DismissEditor) },
        title = { Text("Create a new journal note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = editor.date,
                    onValueChange = { onAction(JournalAction.ChangeEditorDate(it)) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.title,
                    onValueChange = { onAction(JournalAction.ChangeTitle(it)) },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.titleError != null,
                    supportingText = editor.titleError?.let { error ->
                        { Text(error) }
                    },
                )
                OutlinedTextField(
                    value = editor.location,
                    onValueChange = { onAction(JournalAction.ChangeLocation(it)) },
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.time,
                    onValueChange = { onAction(JournalAction.ChangeTime(it)) },
                    label = { Text("Time") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.content,
                    onValueChange = { onAction(JournalAction.ChangeContent(it)) },
                    label = { Text("Note content") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.contentError != null,
                    supportingText = editor.contentError?.let { error ->
                        { Text(error) }
                    },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAction(JournalAction.SaveNote) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(JournalAction.DismissEditor) }) {
                Text("Cancel")
            }
        },
    )
}
