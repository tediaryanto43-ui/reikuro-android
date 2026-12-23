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

private const val EXPLORE_URL = "https://api.reikuroanime.my.id"

@Serializable
data class ExploreAnime(
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val rating: Double? = null,
    val totalEpisodes: Int? = null,
    val latestEpisode: Int? = null,
    val ongoing: Boolean = false,
    val type: String? = null,
    val synopsis: String? = null,
)

@Serializable
data class ExploreResponse(
    val total: Int = 0,
    val items: List<ExploreAnime> = emptyList(),
)

@Serializable
data class ExploreFilters(
    val genres: List<Genre> = emptyList(),
    val types: List<String> = emptyList(),
    val years: List<Int> = emptyList(),
    val studios: List<String> = emptyList(),
)

// airing: "ongoing", "ended", atau kosong (semua).
data class ExploreQuery(
    val genres: List<String> = emptyList(),
    val type: String? = null,
    val year: Int? = null,
    val studio: String? = null,
    val airing: String? = null,
)

object ExploreApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun getFilters(): ExploreFilters {
        val response = client.get("$EXPLORE_URL/anime-filters")
        val code = response.status.value
        if (code !in 200..299) throw Exception("Gagal memuat filter (kode $code).")
        return response.body()
    }

    suspend fun getList(query: ExploreQuery, page: Int, limit: Int = 24): ExploreResponse {
        val response = client.get("$EXPLORE_URL/anime") {
            parameter("page", page)
            parameter("limit", limit)
            if (query.genres.isNotEmpty()) parameter("genre", query.genres.joinToString(","))
            if (query.type != null) parameter("type", query.type)
            if (query.year != null) parameter("year", query.year)
            if (query.studio != null) parameter("studio", query.studio)
            if (query.airing != null) parameter("airing", query.airing)
        }
        val code = response.status.value
        if (code !in 200..299) throw Exception("Gagal memuat data (kode $code).")
        return response.body()
    }
}
