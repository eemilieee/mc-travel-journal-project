package ro.pub.cs.systems.traveljournal.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ro.pub.cs.systems.traveljournal.model.JournalEntry

// Verifies Room DAO queries, sync flags, and field mapping with an in-memory database.
@RunWith(AndroidJUnit4::class)
class EntriesDaoTest {
    private lateinit var database: Database
    private lateinit var dao: EntriesDao
    private lateinit var repo: EntriesRepoImpl

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, Database::class.java).build()
        dao = database.entriesDao()
        repo = EntriesRepoImpl(dao)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertedEntryIsPendingUntilMarkedSynced() = runTest {
        val entry = JournalEntry(
            id = "local-1",
            date = "2026-07-10",
            title = "Mountain hike",
            content = "Sunny trail above the valley.",
            location = "Brasov, Romania",
            time = "09:15",
            mediaUris = listOf("content://media/photo1.jpg"),
        )

        repo.insertEntry(entry)

        val pendingBeforeSync = repo.getSyncableEntries().first()
        assertEquals(listOf(entry), pendingBeforeSync)

        repo.setSynced(entry.id)

        val pendingAfterSync = repo.getSyncableEntries().first()
        assertTrue(pendingAfterSync.isEmpty())

        val storedForDate = repo.getEntriesForDate(entry.date).first()
        assertEquals(listOf(entry), storedForDate)
    }

    @Test
    fun fetchedEntriesAreSavedAsSyncedAndPreserveAllFields() = runTest {
        val downloadedEntry = JournalEntry(
            id = "remote-1",
            date = "2026-08-03",
            title = "Harbor walk",
            content = "Evening breeze by the boats.",
            location = "Constanta, Romania",
            time = "19:40",
            mediaUris = listOf("content://media/photo2.jpg", "content://media/video1.mp4"),
        )

        assertEquals(1, repo.saveFetchedEntries(listOf(downloadedEntry)))
        assertEquals(0, repo.saveFetchedEntries(listOf(downloadedEntry.copy(title = "Duplicate"))))

        val pendingEntries = dao.getSyncableEntries().first()
        assertTrue(pendingEntries.isEmpty())

        val storedEntries = repo.getEntriesForDate(downloadedEntry.date).first()
        assertEquals(listOf(downloadedEntry), storedEntries)

        val edited = downloadedEntry.copy(title = "Local edit")
        repo.updateEntry(edited)
        assertEquals(0, repo.saveFetchedEntries(listOf(downloadedEntry)))
        assertEquals(listOf(edited), repo.getSyncableEntries().first())
    }
}
