package ro.pub.cs.systems.traveljournal.db

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

// singleton wrapper
abstract class DatabaseWrapper : RoomDatabase() {
    companion object {
        // atomic writes
        @Volatile
        private var INSTANCE: Database? = null
        @Volatile
        private var entriesRepo: EntriesRepo? = null

        fun getDatabase(context: Context): Database {
            if (INSTANCE == null) {
                synchronized(this) {
                    // concurrent access -> prevent race conditions
                    INSTANCE = Room.databaseBuilder(
                        context.applicationContext,
                        Database::class.java,
                        "travel_journal.db"
                    ).fallbackToDestructiveMigration().build()
                }
            }

            return INSTANCE!!
        }

        fun getEntriesRepo(context: Context): EntriesRepo {
            if (entriesRepo == null) {
                synchronized(this) {
                    entriesRepo = EntriesRepoImpl(getDatabase(context).entriesDao())
                }
            }

            return entriesRepo!!
        }
    }
}