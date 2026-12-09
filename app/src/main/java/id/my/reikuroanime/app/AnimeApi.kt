package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val BASE_URL = "https://api.reikuroanime.my.id"

@Serializable
data class Genre(
    val name: String,
    val slug: String,
)

@Serializable
data class AnimeSummary(
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val status: String,
    val releaseYear: Int? = null,
    val isFeatured: Boolean = false,
    val genres: List<Genre> = emptyList(),
)

@Serializable
data class AnimeListResponse(
    val status: String,
    val page: Int,
    val limit: Int,
    val total: Int,
    val items: List<AnimeSummary> = emptyList(),
)

object AnimeApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun getAnimeList(page: Int = 1, limit: Int = 20): AnimeListResponse {
        return client.get("$BASE_URL/anime") {
            parameter("page", page)
            parameter("limit", limit)
        }.body()
    }
}
