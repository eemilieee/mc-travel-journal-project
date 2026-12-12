// Connects the Android lifecycle-aware HomeViewModel to the stateless HomeScreen.
// Keeping this wiring separate leaves HomeScreen easy to preview and reuse.
package ro.pub.cs.systems.traveljournal.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

// Collects Home state only while its lifecycle is active, then passes it downward.
@Composable
fun HomeRoute(
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        onPeriodChange = viewModel::selectPeriod,
        onViewAll = onViewAll,
        modifier = modifier,
    )
}
