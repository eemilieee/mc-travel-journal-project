package ro.pub.cs.systems.traveljournal.network

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.db.toDomain

// send the DB entries to the server
@HiltWorker
class SyncWorker @AssistedInject constructor (
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: JournalRepository,
    private val entriesRepo: EntriesRepo
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entries = entriesRepo.getSyncableEntries()
        entries.collect {
            it.forEach { entry ->
                // if there is no such entry, create a new one
                if (repository.getEntry(entry.id).getOrNull() == null)
                    repository.saveEntry(entry.toDomain())
                else
                    repository.updateEntry(entry.toDomain())

                // the entry is sent only once
                entriesRepo.setSynced(entry.id)
            }
        }

        return Result.success()
    }
}