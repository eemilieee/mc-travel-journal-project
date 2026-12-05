// Stateless Compose UI for selecting a travel date, fetching and pushing remote entries,
// selecting entries for update/delete, and editing an entry.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
// Renders journal state and sends user actions upward without changing state directly.
fun JournalScreen(
    uiState: JournalUiState,
    onAction: (JournalAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }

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

        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = "Select date from calendar",
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Selected date: ${uiState.selectedDate}")
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Entries for ${uiState.selectedDate}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onAction(JournalAction.FetchEntriesForDate(uiState.selectedDate)) },
                    enabled = !uiState.isSyncing,
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Fetch entries for date",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (uiState.isSyncing) "Loading..." else "Fetch date")
                }

                FilledTonalButton(
                    onClick = { onAction(JournalAction.SyncEntriesByDateToServer(uiState.selectedDate)) },
                    enabled = !uiState.isSyncing,
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Send entries to server",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (uiState.isSyncing) "Syncing..." else "Sync to server")
                }

                Button(
                    onClick = { onAction(JournalAction.OpenEditor) },
                    enabled = !uiState.isSyncing,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add entry")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add entry")
                }
            }
        }

        uiState.syncMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }

        if (uiState.selectedEntryIds.isNotEmpty()) {
            SelectionActionBar(
                selectedCount = uiState.selectedEntryIds.size,
                canUpdate = uiState.selectedEntryIds.size == 1,
                onUpdateClick = {
                    val targetId = uiState.selectedEntryIds.firstOrNull()
                    if (targetId != null) {
                        onAction(JournalAction.StartUpdateSelected(targetId))
                    }
                },
                onDeleteClick = {
                    onAction(JournalAction.DeleteSelectedEntries(uiState.selectedEntryIds.toList()))
                },
            )
        }

        if (uiState.entriesForSelectedDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No entries recorded for this date.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = uiState.entriesForSelectedDate,
                    key = { it.id },
                ) { entry ->
                    EntryCard(
                        entry = entry,
                        isSelected = entry.id in uiState.selectedEntryIds,
                        onToggleSelect = { onAction(JournalAction.ToggleEntrySelection(entry.id)) },
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        CalendarDatePickerDialog(
            initialDate = uiState.selectedDate,
            onDateSelected = { pickedDate ->
                onAction(JournalAction.SelectDate(pickedDate))
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }

    uiState.editor?.let { editor ->
        AddEntryDialog(
            editor = editor,
            onAction = onAction,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Displays a Material 3 calendar dialog initialized to the currently selected date.
private fun CalendarDatePickerDialog(
    initialDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = remember(initialDate) {
        runCatching {
            LocalDate.parse(initialDate, DateTimeFormatter.ISO_LOCAL_DATE)
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatted = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .format(DateTimeFormatter.ISO_LOCAL_DATE)
                        onDateSelected(formatted)
                    } ?: onDismiss()
                },
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
// Shows selection count and action buttons to update (single item) or delete selected items.
private fun SelectionActionBar(
    selectedCount: Int,
    canUpdate: Boolean,
    onUpdateClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$selectedCount selected",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onUpdateClick,
                    enabled = canUpdate,
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Update selected entry",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Update")
                }

                Button(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete selected entries",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete")
                }
            }
        }
    }
}

@Composable
// Displays one journal entry with selection checkbox, time, location, and written content.
private fun EntryCard(
    entry: JournalEntry,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
) {
    Card(
        onClick = onToggleSelect,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(top = 12.dp, bottom = 16.dp, end = 16.dp, start = 4.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = entry.time,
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
                        text = entry.location,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
// Renders the editor state and reports field changes, save, or dismissal as actions.
private fun AddEntryDialog(
    editor: JournalEditorUiState,
    onAction: (JournalAction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onAction(JournalAction.DismissEditor) },
        title = { Text("Create a new journal entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = editor.date,
                    onValueChange = { onAction(JournalAction.ChangeEditorDate(it)) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.dateError != null,
                    supportingText = if (editor.dateError != null) {
                        { Text(editor.dateError) }
                    } else null,
                )
                OutlinedTextField(
                    value = editor.title,
                    onValueChange = { onAction(JournalAction.ChangeTitle(it)) },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.titleError != null,
                    supportingText = if (editor.titleError != null) {
                        { Text(editor.titleError) }
                    } else null,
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
                    label = { Text("Time (HH:mm)") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.timeError != null,
                    supportingText = if (editor.timeError != null) {
                        { Text(editor.timeError) }
                    } else null,
                )
                OutlinedTextField(
                    value = editor.content,
                    onValueChange = { onAction(JournalAction.ChangeContent(it)) },
                    label = { Text("Entry content") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = editor.contentError != null,
                    supportingText = if (editor.contentError != null) {
                        { Text(editor.contentError) }
                    } else null,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAction(JournalAction.SaveEntry) },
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

@Preview(showBackground = true)
@Composable
// Previews the stateless Journal screen with sample state and a no-op action sink.
private fun JournalScreenPreview() {
    TravelJournalTheme {
        JournalScreen(
            uiState = JournalUiState(
                availableDates = listOf("2025-06-10"),
                selectedDate = "2025-06-10",
                entriesForSelectedDate = listOf(
                    JournalEntry(
                        id = "preview",
                        date = "2025-06-10",
                        title = "Colosseum tour",
                        content = "A preview journal entry.",
                        location = "Rome, Italy",
                        time = "10:00",
                    ),
                ),
            ),
            onAction = {},
        )
    }
}
