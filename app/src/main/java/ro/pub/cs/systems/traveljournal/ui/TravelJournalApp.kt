// Top-level Compose UI that connects the shared app bars to the three feature routes.
// Feature state now comes from ViewModels; integer navigation remains temporary.
// Navigation Compose will replace that final app-level state in a later step.
package ro.pub.cs.systems.traveljournal.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ro.pub.cs.systems.traveljournal.ui.home.HomeRoute
import ro.pub.cs.systems.traveljournal.ui.journal.JournalRoute
import ro.pub.cs.systems.traveljournal.ui.map.MapScreen
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Assembles the current app shell and chooses which feature screen is visible.
fun TravelJournalApp() {
    var selectedBottomTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (selectedBottomTab) {
                            0 -> "Travel journal"
                            1 -> "Journal notes"
                            else -> "Travel map"
                        },
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = selectedBottomTab == 0,
                    onClick = { selectedBottomTab = 0 },
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Book, contentDescription = "Journal") },
                    label = { Text("Journal notes") },
                    selected = selectedBottomTab == 1,
                    onClick = { selectedBottomTab = 1 },
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Map, contentDescription = "Map") },
                    label = { Text("Map") },
                    selected = selectedBottomTab == 2,
                    onClick = { selectedBottomTab = 2 },
                )
            }
        },
    ) { innerPadding ->
        when (selectedBottomTab) {
            0 -> HomeRoute(
                modifier = Modifier.padding(innerPadding),
            )
            1 -> JournalRoute(
                modifier = Modifier.padding(innerPadding),
            )
            2 -> MapScreen(modifier = Modifier.padding(innerPadding))
        }
    }
}

@Preview(showBackground = true)
@Composable
// Provides an Android Studio preview of the complete application shell.
private fun TravelJournalAppPreview() {
    TravelJournalTheme {
        TravelJournalApp()
    }
}
