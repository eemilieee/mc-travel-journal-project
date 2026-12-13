package ro.pub.cs.systems.traveljournal.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import ro.pub.cs.systems.traveljournal.db.DatabaseWrapper
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.model.JournalEntry
import ro.pub.cs.systems.traveljournal.model.TravelSummary
import ro.pub.cs.systems.traveljournal.model.Trip

class HomeViewModel(repo: EntriesRepo) : ViewModel() {
    companion object {
        val Factory = viewModelFactory {
            initializer {
                val repo = DatabaseWrapper.getEntriesRepo(checkNotNull(this[APPLICATION_KEY]))
                HomeViewModel(repo)
            }
        }
    }

    private val period = MutableStateFlow("")

    fun selectPeriod(datePrefix: String) {
        period.value = datePrefix
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState = period.flatMapLatest { prefix ->
        combine(repo.getYears(), repo.getFilteredEntries(prefix)) { years, entries ->
            HomeUiState(travelSummary(entries), years, prefix)
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HomeUiState(travelSummary(emptyList())),
    )
}

private fun travelSummary(entries: List<JournalEntry>): TravelSummary {
    val trips = entries.map { entry ->
        // Journal stores a free-text location, conventionally "City, Country".
        val location = entry.location.trim()
        val media = entry.mediaUris.map { it.substringBefore('?').substringBefore('#').lowercase() }
        Trip(
            id = entry.id,
            title = entry.title,
            location = location.substringBeforeLast(',').trim(),
            country = location.substringAfterLast(',', "").trim(),
            date = entry.date,
            photosCount = media.count { "/images/media/" in it || it.substringAfterLast('.') in photoExtensions },
            videosCount = media.count { "/video/media/" in it || it.substringAfterLast('.') in videoExtensions },
            notesSummary = entry.content,
        )
    }

    val countries = rankedDestinations(trips.map { it.country })
    return TravelSummary(
        totalTrips = trips.size,
        totalCountries = countries.size,
        totalPhotos = trips.sumOf { it.photosCount },
        totalVideos = trips.sumOf { it.videosCount },
        mostVisitedCountries = countries.take(4),
        topPlaces = rankedDestinations(trips.map { it.location }).take(4),
        recentTrips = trips.take(3),
    )
}

private fun rankedDestinations(names: List<String>): List<String> =
    names.filter { it.isNotBlank() }
        .groupBy { it.lowercase() }
        .values.sortedByDescending { it.size }
        .map { it.first() }

private val photoExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "gif", "avif", "bmp")
private val videoExtensions = setOf("mp4", "m4v", "mov", "webm", "mkv", "avi", "3gp")
