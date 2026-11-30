// Top-level Compose UI that connects the shared app bars to the three feature screens.
// The prototype data still lives here temporarily and will move into ViewModels next.
// Navigation is also temporary until Navigation Compose is introduced in a later step.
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ro.pub.cs.systems.traveljournal.model.JournalNote
import ro.pub.cs.systems.traveljournal.model.TravelSummary
import ro.pub.cs.systems.traveljournal.model.Trip
import ro.pub.cs.systems.traveljournal.ui.home.HomeScreen
import ro.pub.cs.systems.traveljournal.ui.journal.JournalNotesScreen
import ro.pub.cs.systems.traveljournal.ui.map.MapScreen
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Assembles the current app shell and chooses which feature screen is visible.
fun TravelJournalApp() {
    val travelSummary = remember {
        TravelSummary(
            totalTrips = 14,
            totalCountries = 9,
            totalPhotos = 412,
            totalVideos = 38,
            mostVisitedCountries = listOf("Italy", "France", "Japan", "Greece"),
            topPlaces = listOf("Rome", "Paris", "Kyoto", "Santorini"),
            recentTrips = listOf(
                Trip("1", "Autumn in Kyoto", "Kyoto", "Japan", "Oct 2025", 85, 7, "Temples, autumn foliage, and traditional tea houses."),
                Trip("2", "Roman holiday", "Rome", "Italy", "Jun 2025", 120, 10, "Colosseum, Vatican City, and amazing pasta."),
                Trip("3", "Greek island hopping", "Santorini", "Greece", "Aug 2024", 95, 12, "Sunset views in Oia and volcanic beaches."),
            ),
        )
    }

    var selectedBottomTab by remember { mutableIntStateOf(0) }
    val notesList = remember {
        mutableStateListOf(
            JournalNote("1", "2025-10-15", "Visiting Kinkaku-ji", "The Golden Pavilion looked stunning in the morning light. Lots of tourists but totally worth it.", "Kyoto, Japan", "09:30 AM"),
            JournalNote("2", "2025-10-15", "Arashiyama Bamboo Grove", "Walked through the towering bamboo stalks. Peaceful morning stroll.", "Kyoto, Japan", "03:15 PM"),
            JournalNote("3", "2025-06-10", "Colosseum tour", "Stepping back in time to ancient Rome. The scale is breathtaking.", "Rome, Italy", "10:00 AM"),
            JournalNote("4", "2024-08-20", "Oia sunset", "Watched the world-famous Santorini sunset from the castle ruins.", "Santorini, Greece", "07:45 PM"),
        )
    }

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
            0 -> HomeScreen(
                travelSummary = travelSummary,
                modifier = Modifier.padding(innerPadding),
            )
            1 -> JournalNotesScreen(
                notes = notesList,
                onAddNote = notesList::add,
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
