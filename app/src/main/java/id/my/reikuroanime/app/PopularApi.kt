package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val POPULAR_URL = "https://api.reikuroanime.my.id/popular"

@Serializable
data class PopularAnime(
    val rank: Int,
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val rating: Double? = null,
    val totalEpisodes: Int? = null,
    val latestEpisode: Int? = null,
    val ongoing: Boolean = false,
) {
    // Ongoing: episode terbaru. Tamat: total episode, kalau kosong episode terbaru.
    val episodeCount: Int?
        get() = if (ongoing) latestEpisode else totalEpisodes ?: latestEpisode
}

@Serializable
data class PopularResponse(
    val items: List<PopularAnime> = emptyList(),
)

object PopularApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun getPopular(): List<PopularAnime> {
        val response = client.get(POPULAR_URL)
        val code = response.status.value
        if (code !in 200..299) throw Exception("Gagal memuat Popular Now (kode $code).")
        return response.body<PopularResponse>().items
    }
}
