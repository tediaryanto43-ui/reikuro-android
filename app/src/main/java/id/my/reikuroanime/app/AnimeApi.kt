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
    val totalEpisodes: Int? = null,
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val status: String,
    val releaseYear: Int? = null,
    val isFeatured: Boolean = false,
    val rating: Double? = null,
    val genres: List<Genre> = emptyList(),
    val isNew: Boolean = false,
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
    val rating: Double? = null,
    val type: String? = null,
    val studio: String? = null,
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

// Satu anime di Perpustakaan (dari GET /me/bookmarks).
@Serializable
data class BookmarkEntry(
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val status: String = "",
    val rating: Double? = null,
    val totalEpisodes: Int? = null,
    val latestEpisode: Int? = null,
    val airing: Boolean = false,
)

@Serializable
data class BookmarkListResponse(
    val status: String = "",
    val total: Int = 0,
    val items: List<BookmarkEntry> = emptyList(),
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

// Progres tonton satu episode (dari GET /anime/:slug/progress).
@Serializable
data class EpisodeProgressItem(
    val episodeId: String,
    val progressSeconds: Int = 0,
    val durationSeconds: Int? = null,
    val completed: Boolean = false,
)

@Serializable
data class AnimeProgressResponse(
    val status: String = "",
    val items: List<EpisodeProgressItem> = emptyList(),
)

// Satu entri jadwal tayang (dari GET /schedules). dayOfWeek: 1 = Senin sampai 7 = Minggu.
@Serializable
data class ScheduleEntry(
    val dayOfWeek: Int,
    val airTime: String,
    val delayMinutes: Int? = null,
    val animeId: String = "",
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
)

@Serializable
data class ScheduleResponse(
    val status: String = "",
    val items: List<ScheduleEntry> = emptyList(),
)

// Anime induk pada daftar episode terbaru.
@Serializable
data class LatestAnime(
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val rating: Double? = null,
)

// Satu episode terbaru (satu per anime) untuk bagian New Episode.
@Serializable
data class LatestEpisode(
    val id: String,
    val number: Int,
    val title: String? = null,
    val thumbnailUrl: String? = null,
    val durationSeconds: Int? = null,
    val publishedAt: String,
    val viewCount: Long = 0,
    val totalViews: Long = 0,
    val anime: LatestAnime,
)

@Serializable
data class LatestEpisodesResponse(
    val status: String = "",
    val total: Int = 0,
    val items: List<LatestEpisode> = emptyList(),
)

@Serializable
data class ContinueEpisode(
    val id: String,
    val number: Int,
    val title: String? = null,
    val thumbnailUrl: String? = null,
)

@Serializable
data class ContinueAnime(
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
)

// Satu baris Continue Watching: episode yang belum selesai beserta progresnya.
@Serializable
data class WatchItem(
    val episode: ContinueEpisode,
    val anime: ContinueAnime,
    val progressSeconds: Int = 0,
    val durationSeconds: Int? = null,
    val completed: Boolean = false,
    val watchedAt: String = "",
)

@Serializable
data class ContinueResponse(
    val status: String = "",
    val items: List<WatchItem> = emptyList(),
)

@Serializable
data class HistoryResponse(
    val status: String = "",
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val items: List<WatchItem> = emptyList(),
)

@Serializable
data class UserResult(
    val publicId: Int,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val level: Int = 1,
)

@Serializable
data class UserSearchResponse(
    val status: String = "",
    val items: List<UserResult> = emptyList(),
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

    // sort: popularity, newest, atau title (kosong = bawaan server, popularity).
    suspend fun getAnimeList(
        page: Int = 1,
        limit: Int = 20,
        sort: String? = null,
    ): AnimeListResponse {
        val response = client.get("$BASE_URL/anime") {
            parameter("page", page)
            parameter("limit", limit)
            if (sort != null) parameter("sort", sort)
        }
        checkOk(response, "Daftar anime tidak ditemukan.")
        return response.body()
    }

    suspend fun getSchedules(): List<ScheduleEntry> {
        val response = client.get("$BASE_URL/schedules")
        checkOk(response, "Jadwal tidak ditemukan.")
        return response.body<ScheduleResponse>().items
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

    // Episode terbaru dari semua anime, satu episode per anime (publik, tanpa login).
    suspend fun getLatestEpisodes(limit: Int = 12): List<LatestEpisode> {
        val response = client.get("$BASE_URL/episodes/latest") {
            parameter("limit", limit)
        }
        checkOk(response, "Episode terbaru tidak ditemukan.")
        return response.body<LatestEpisodesResponse>().items
    }

    // Episode yang belum selesai ditonton akun ini, satu per anime, terbaru dulu.
    suspend fun getContinueWatching(accessToken: String, limit: Int = 10): List<WatchItem> {
        val response = client.get("$BASE_URL/me/continue-watching") {
            parameter("limit", limit)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<ContinueResponse>().items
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

    suspend fun getBookmarks(accessToken: String): List<BookmarkEntry> {
        val response = client.get("$BASE_URL/me/bookmarks") {
            parameter("limit", 50)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<BookmarkListResponse>().items
    }

    // Riwayat tonton, terbaru dulu, per halaman.
    suspend fun getHistory(accessToken: String, page: Int): HistoryResponse {
        val response = client.get("$BASE_URL/me/history") {
            parameter("page", page)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    suspend fun searchAnime(q: String): AnimeListResponse {
        val response = client.get("$BASE_URL/anime") {
            parameter("q", q)
            parameter("limit", 50)
        }
        checkOk(response, "Anime tidak ditemukan.")
        return response.body()
    }

    suspend fun searchUsers(accessToken: String, q: String): List<UserResult> {
        val response = client.get("$BASE_URL/users/search") {
            parameter("q", q)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<UserSearchResponse>().items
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

    // Progres tonton semua episode anime ini (episode yang belum pernah ditonton tidak ada).
    suspend fun getProgress(slug: String, accessToken: String): List<EpisodeProgressItem> {
        val response = client.get("$BASE_URL/anime/$slug/progress") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<AnimeProgressResponse>().items
    }
}
