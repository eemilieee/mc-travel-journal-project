package ro.pub.cs.systems.traveljournal.network

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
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
        return try {
            val entries = entriesRepo.getSyncableEntries().first()
            if (entries.isEmpty()) {
                return Result.success()
            }

            var hasFailures = false

            for (entry in entries) {
                val domainEntry = entry.toDomain()
                val getResult = repository.getEntry(entry.id)

                val syncResult: kotlin.Result<ro.pub.cs.systems.traveljournal.model.JournalEntry> = getResult.fold(
                    onSuccess = { existing ->
                        if (existing == null) {
                            repository.saveEntry(domainEntry)
                        } else {
                            repository.updateEntry(domainEntry)
                        }
                    },
                    onFailure = { error ->
                        kotlin.Result.failure(error)
                    }
                )

                if (syncResult.isSuccess) {
                    entriesRepo.setSynced(entry.id)
                } else {
                    hasFailures = true
                }
            }

            if (hasFailures) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }
}