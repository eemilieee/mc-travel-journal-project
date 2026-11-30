// Defines the named top-level destinations shown in the app's bottom navigation bar.
// Keeping route, title, label, and icon together prevents duplicated navigation metadata.
package ro.pub.cs.systems.traveljournal.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.ui.graphics.vector.ImageVector

// Represents one address that Navigation Compose can place on its back stack.
enum class AppDestination(
    val route: String,
    val title: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(
        route = "home",
        title = "Travel journal",
        label = "Home",
        icon = Icons.Default.Home,
    ),
    JOURNAL(
        route = "journal",
        title = "Journal notes",
        label = "Journal notes",
        icon = Icons.Default.Book,
    ),
    MAP(
        route = "map",
        title = "Travel map",
        label = "Map",
        icon = Icons.Default.Map,
    ),
    ;

    companion object {
        // Converts a route from the current back-stack entry into app metadata.
        fun fromRoute(route: String?): AppDestination =
            entries.firstOrNull { it.route == route } ?: HOME
    }
}
