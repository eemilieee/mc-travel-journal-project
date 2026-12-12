// Connects the Android lifecycle-aware JournalViewModel to the stateless Journal screen.
// State flows downward, while every user interaction returns through JournalAction.
package ro.pub.cs.systems.traveljournal.ui.journal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

// Owns ViewModel creation so JournalScreen depends only on plain state and callbacks.
@Composable
fun JournalRoute(
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = viewModel(factory = JournalViewModel.Factory()),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    JournalScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}
