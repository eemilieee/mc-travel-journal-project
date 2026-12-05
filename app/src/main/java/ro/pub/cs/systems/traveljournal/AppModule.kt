package ro.pub.cs.systems.traveljournal

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ro.pub.cs.systems.traveljournal.db.EntriesDao
import ro.pub.cs.systems.traveljournal.db.EntriesRepo
import ro.pub.cs.systems.traveljournal.db.EntriesRepoImpl
import ro.pub.cs.systems.traveljournal.db.Database
import ro.pub.cs.systems.traveljournal.network.JournalAPI
import ro.pub.cs.systems.traveljournal.network.JournalRepository
import ro.pub.cs.systems.traveljournal.network.RetrofitInstance
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): Database =
        Room.databaseBuilder(context, Database::class.java, "travel_journal.db").build()

    @Provides
    fun provideEntriesDao(database: Database): EntriesDao = database.entriesDao()

    @Provides
    @Singleton
    fun provideEntriesRepo(entriesDao: EntriesDao): EntriesRepo = EntriesRepoImpl(entriesDao)

    @Provides
    @Singleton
    fun provideJournalApi(): JournalAPI = RetrofitInstance.journalApi

    @Provides
    @Singleton
    fun provideJournalRepository(api: JournalAPI): JournalRepository = JournalRepository(api)
}