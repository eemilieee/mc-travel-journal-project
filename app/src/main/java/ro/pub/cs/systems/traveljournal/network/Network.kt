package ro.pub.cs.systems.traveljournal.network

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object RetrofitInstance {
    private const val BASE_URL = "https://traveljournal-4262a-default-rtdb.europe-west1.firebasedatabase.app/"

    private val json = Json { ignoreUnknownKeys = true }

    val journalApi: JournalAPI by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(JournalAPI::class.java)
    }
}