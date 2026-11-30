// Top-level Compose UI that connects shared app bars to the Navigation Compose graph.
// The current destination comes from the back stack rather than UI-owned tab state.
// Feature state remains owned by each destination's ViewModel.
package ro.pub.cs.systems.traveljournal.ui

import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ro.pub.cs.systems.traveljournal.navigation.AppDestination
import ro.pub.cs.systems.traveljournal.navigation.TravelJournalNavHost
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// Assembles the app shell while Navigation Compose chooses the visible destination.
fun TravelJournalApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentNavDestination = navBackStackEntry?.destination
    val currentAppDestination = AppDestination.fromRoute(currentNavDestination?.route)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(currentAppDestination.title)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    val isSelected = currentNavDestination
                        ?.hierarchy
                        ?.any { it.route == destination.route } == true

                    NavigationBarItem(
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label,
                            )
                        },
                        label = { Text(destination.label) },
                        selected = isSelected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(AppDestination.HOME.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }
        },
    ) { innerPadding ->
        TravelJournalNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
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
