package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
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

@Serializable
data class ScheduleItem(
    val dayOfWeek: Int,
    val airTime: String,
)

@Serializable
data class AnimeDetail(
    val id: String,
    val title: String,
    val slug: String,
    val synopsis: String? = null,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val status: String,
    val releaseYear: Int? = null,
    val episodeCount: Int = 0,
    val genres: List<Genre> = emptyList(),
    val schedule: List<ScheduleItem> = emptyList(),
)

@Serializable
data class AnimeDetailResponse(
    val status: String,
    val anime: AnimeDetail,
)

@Serializable
data class Episode(
    val id: String,
    val number: Int,
    val title: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Int? = null,
    val publishedAt: String,
    val viewCount: Long = 0,
)

@Serializable
data class EpisodeListResponse(
    val status: String,
    val total: Int = 0,
    val items: List<Episode> = emptyList(),
)

object AnimeApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private fun checkOk(response: HttpResponse, notFoundMessage: String) {
        val code = response.status.value
        if (code in 200..299) return
        throw Exception(if (code == 404) notFoundMessage else "Gagal memuat data (kode $code).")
    }

    suspend fun getAnimeList(page: Int = 1, limit: Int = 20): AnimeListResponse {
        return client.get("$BASE_URL/anime") {
            parameter("page", page)
            parameter("limit", limit)
        }.body()
    }

    suspend fun getAnime(slug: String): AnimeDetail {
        val response = client.get("$BASE_URL/anime/$slug")
        checkOk(response, "Anime tidak ditemukan.")
        return response.body<AnimeDetailResponse>().anime
    }

    suspend fun getEpisodes(slug: String): List<Episode> {
        val response = client.get("$BASE_URL/anime/$slug/episodes")
        checkOk(response, "Anime tidak ditemukan.")
        return response.body<EpisodeListResponse>().items
    }
}
