package ro.pub.cs.systems.traveljournal.network

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class JournalEntryDto(
    val id: String? = null,
    val date: String,
    val title: String,
    val content: String,
    val location: String,
    val time: String,
)

@Serializable
data class FirebasePostResponse(
    val name: String,
)

interface JournalAPI {
    @GET("entries.json")
    suspend fun getEntries(): Map<String, JournalEntryDto>?

    @POST("entries.json")
    suspend fun createEntry(@Body entry: JournalEntryDto): FirebasePostResponse
}
