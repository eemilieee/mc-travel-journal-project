package ro.pub.cs.systems.traveljournal.network

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class JournalEntryDto(
    val id: String? = null,
    val date: String,
    val title: String,
    val content: String,
    val location: String,
    val time: String,
    val mediaUris: List<String> = emptyList(),
)

@Serializable
data class FirebasePostResponse(
    val name: String,
)

interface JournalAPI {
    @GET("entries.json")
    suspend fun getEntries(): Map<String, JournalEntryDto>

    @GET("entries.json")
    suspend fun getEntriesByDate(
        @Query("orderBy") orderBy: String = "\"date\"",
        @Query("equalTo") date: String,
    ): Map<String, JournalEntryDto>?

    @GET("entries/{id}.json")
    suspend fun getEntry(
        @Path("id") id: String,
    ): JournalEntryDto?

    @POST("entries.json")
    suspend fun createEntry(@Body entry: JournalEntryDto): FirebasePostResponse

    @PUT("entries/{entryId}.json")
    suspend fun updateEntry(
        @Path("entryId") entryId: String,
        @Body entry: JournalEntryDto,
    ): JournalEntryDto
}
