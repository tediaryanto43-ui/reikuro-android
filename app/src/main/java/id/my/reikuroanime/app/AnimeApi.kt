package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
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
    val bookmarkCount: Int = 0,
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

@Serializable
data class BookmarkResponse(
    val status: String = "",
    val bookmarked: Boolean = false,
)

@Serializable
data class AccessResponse(
    val status: String = "",
    val tokenBalance: Int = 0,
    val premiumActive: Boolean = false,
)

@Serializable
data class UnlocksResponse(
    val status: String = "",
    val episodeIds: List<String> = emptyList(),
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

    // Untuk rute yang butuh login: galat memakai ApiException agar kode 401 bisa dikenali.
    private fun authCheck(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        val message = when (code) {
            401 -> "Sesi habis, silakan masuk lagi."
            404 -> "Anime tidak ditemukan."
            else -> "Gagal memproses (kode $code)."
        }
        throw ApiException(message, code)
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

    suspend fun getBookmark(animeId: String, accessToken: String): Boolean {
        val response = client.get("$BASE_URL/anime/$animeId/bookmark") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<BookmarkResponse>().bookmarked
    }

    suspend fun setBookmark(animeId: String, accessToken: String, saved: Boolean): Boolean {
        val url = "$BASE_URL/anime/$animeId/bookmark"
        val response = if (saved) {
            client.put(url) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        } else {
            client.delete(url) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }
        authCheck(response)
        return response.body<BookmarkResponse>().bookmarked
    }

    // Saldo token dan status premium akun yang sedang masuk.
    suspend fun getAccess(accessToken: String): AccessResponse {
        val response = client.get("$BASE_URL/me/access") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    // Id episode anime ini yang sudah dibuka pengguna dengan token.
    suspend fun getUnlocks(slug: String, accessToken: String): List<String> {
        val response = client.get("$BASE_URL/anime/$slug/unlocks") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<UnlocksResponse>().episodeIds
    }
}
