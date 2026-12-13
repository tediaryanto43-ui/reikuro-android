package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val TITLE_BASE_URL = "https://api.reikuroanime.my.id"

// Satu gelar dari GET /me/titles.
@Serializable
data class TitleEntry(
    val id: Int = 0,
    val slug: String = "",
    val name: String = "",
    val levelMin: Int = 1,
    val levelMax: Int = 1,
    val unlocked: Boolean = false,
    val unlockedAt: String? = null,
    val selected: Boolean = false,
)

// Jawaban GET /me/titles.
@Serializable
data class TitleListResponse(
    val status: String = "",
    val level: Int = 1,
    val activeTitleId: Int? = null,
    val titles: List<TitleEntry> = emptyList(),
)

// Jawaban PUT /me/title.
@Serializable
data class TitleSelectResponse(
    val status: String = "",
    val activeTitleId: Int = 0,
)

// Isi permintaan PUT /me/title.
@Serializable
private data class TitleSelectRequest(val titleId: Int)

object TitleApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    // Galat memakai ApiException agar 401 dikenali AuthGate.
    private fun authCheck(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        val message = when (code) {
            401 -> "Sesi habis, silakan masuk lagi."
            403 -> "Gelar ini belum terbuka."
            404 -> "Gelar tidak ditemukan."
            else -> "Gagal memproses (kode $code)."
        }
        throw ApiException(message, code)
    }

    suspend fun getTitles(accessToken: String): TitleListResponse {
        val response = client.get("$TITLE_BASE_URL/me/titles") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    suspend fun selectTitle(accessToken: String, titleId: Int): TitleSelectResponse {
        val response = client.put("$TITLE_BASE_URL/me/title") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(TitleSelectRequest(titleId))
        }
        authCheck(response)
        return response.body()
    }
}
