// Declares which composable belongs to each named application destination.
// This is the single map between navigation routes and feature entry points.
package ro.pub.cs.systems.traveljournal.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import ro.pub.cs.systems.traveljournal.ui.home.HomeRoute
import ro.pub.cs.systems.traveljournal.ui.journal.JournalRoute
import ro.pub.cs.systems.traveljournal.ui.map.MapScreen

// Hosts the three top-level screens and starts the application on Home.
@Composable
fun TravelJournalNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = AppDestination.HOME.route,
        modifier = modifier,
    ) {
        composable(AppDestination.HOME.route) {
            HomeRoute(onViewAll = { navController.navigate(AppDestination.JOURNAL.route) })
        }
        composable(AppDestination.JOURNAL.route) {
            JournalRoute()
        }
        composable(AppDestination.MAP.route) {
            MapScreen()
        }
    }
}
