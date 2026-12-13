// Compose UI for the Home feature: greeting, travel statistics, and recent trips.
// Its smaller private composables keep each visual section easy to find and change.
package ro.pub.cs.systems.traveljournal.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ro.pub.cs.systems.traveljournal.model.TravelSummary
import ro.pub.cs.systems.traveljournal.model.Trip
import ro.pub.cs.systems.traveljournal.ui.components.PeriodFilters
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Calendar
import java.util.Locale

// Groups the three values that change together for the time-based greeting card.
private data class GreetingInfo(
    val greeting: String,
    val icon: ImageVector,
    val subtext: String,
)

@Composable
// Renders the complete Home screen from the immutable state it receives.
fun HomeScreen(
    uiState: HomeUiState,
    onPeriodChange: (String) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val travelSummary = uiState.travelSummary

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            GreetingHeader()
        }

        item {
            TravelSummaryOverview(uiState, onPeriodChange)
        }

        item {
            MostVisitedSection(
                countries = travelSummary.mostVisitedCountries,
                places = travelSummary.topPlaces,
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Recent journeys",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onViewAll) { Text("View all") }
            }
        }

        if (travelSummary.recentTrips.isEmpty()) {
            item {
                Text(
                    text = if (uiState.datePrefix.isEmpty()) "Add your first entry in Journal to see it here."
                        else "No entries for this period.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        items(travelSummary.recentTrips, key = { it.id }) { trip ->
            TripCard(trip = trip)
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
// Chooses and displays a greeting based on the device's current hour.
private fun GreetingHeader() {
    val (greeting, icon, subtext) = when (Calendar.getInstance()[Calendar.HOUR_OF_DAY]) {
        in 5..11 -> GreetingInfo("Good morning", Icons.Default.WbSunny, "Ready to explore the world today?")
        in 12..13 -> GreetingInfo("Good noon", Icons.Default.LightMode, "Midday break! Planning your next adventure?")
        in 14..17 -> GreetingInfo("Good afternoon", Icons.Default.WbTwilight, "Hope your travels are going wonderfully.")
        else -> GreetingInfo("Good night", Icons.Default.Nightlight, "Rest well, dreaming of future destinations.")
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = greeting,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "$greeting, traveler!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
// Arranges the four high-level travel counters into a compact grid.
private fun TravelSummaryOverview(uiState: HomeUiState, onPeriodChange: (String) -> Unit) {
    val summary = uiState.travelSummary
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Travel stats",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        PeriodFilters(uiState.years, uiState.datePrefix, onPeriodChange)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                title = "Total no. of trips",
                value = summary.totalTrips.toString(),
                icon = Icons.Default.FlightTakeoff,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = "Countries",
                value = summary.totalCountries.toString(),
                icon = Icons.Default.Public,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatCard(
                title = "Photos",
                value = summary.totalPhotos.toString(),
                icon = Icons.Default.PhotoLibrary,
                modifier = Modifier.weight(1f),
            )
            StatCard(
                title = "Videos",
                value = summary.totalVideos.toString(),
                icon = Icons.Default.Videocam,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
// Renders one reusable statistic card with its icon, number, and label.
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
// Displays the most frequently visited countries and places.
private fun MostVisitedSection(countries: List<String>, places: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = "Most visited",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Most visited destinations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }

            Text(
                text = "Countries: ${countries.joinToString(", ").ifEmpty { "—" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = "Top places: ${places.joinToString(", ").ifEmpty { "—" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

private val journeyMonth = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

private fun journeyDate(date: String): String = try {
    LocalDate.parse(date).format(journeyMonth)
} catch (_: DateTimeParseException) {
    date
}

@Composable
// Renders one recent trip and its location, description, and media totals.
private fun TripCard(trip: Trip) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = trip.title,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Badge(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        journeyDate(trip.date),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            val location = listOf(trip.location, trip.country).filter { it.isNotBlank() }.joinToString(", ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Location",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = location.ifEmpty { "—" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Text(
                text = trip.notesSummary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Photo,
                        contentDescription = "Photos",
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${trip.photosCount} photos", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = "Videos",
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${trip.videosCount} videos", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
// Previews the stateless Home screen without creating a ViewModel or navigation owner.
private fun HomeScreenPreview() {
    TravelJournalTheme {
        HomeScreen(
            onPeriodChange = {},
            onViewAll = {},
            uiState = HomeUiState(
                travelSummary = TravelSummary(
                    totalTrips = 1,
                    totalCountries = 1,
                    totalPhotos = 12,
                    totalVideos = 2,
                    mostVisitedCountries = listOf("Italy"),
                    topPlaces = listOf("Rome"),
                    recentTrips = listOf(
                        Trip("preview", "Roman holiday", "Rome", "Italy", "Jun 2025", 12, 2, "A short preview journey."),
                    ),
                ),
            ),
        )
    }
}
