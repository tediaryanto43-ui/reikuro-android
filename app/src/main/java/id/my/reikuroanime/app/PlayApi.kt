package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val PLAY_BASE_URL = "https://api.reikuroanime.my.id"

// Satu server video milik episode (alamat langsung mp4 atau m3u8).
@Serializable
data class PlayServer(
    val name: String = "",
    val embedUrl: String = "",
)

// Jawaban 200 dari POST /episodes/:id/play.
// access: "premium", "unlocked" (sudah pernah dibuka), atau "token_spent" (baru memakai 1 token).
@Serializable
data class PlayResponse(
    val status: String = "",
    val access: String = "",
    val tokenBalance: Int = 0,
    val servers: List<PlayServer> = emptyList(),
    val qualities: List<Int> = emptyList(),
)

@Serializable
private data class PlayErrorBody(
    val message: String = "",
    val code: String = "",
)

// Isi PUT /episodes/:id/progress.
@Serializable
private data class ProgressBody(
    val progressSeconds: Int,
    val durationSeconds: Int,
)

// Hasil memutar episode. Galat 401 dan galat lain dilempar sebagai ApiException.
sealed interface PlayResult {
    data class Success(val data: PlayResponse) : PlayResult
    data class NoTokens(val message: String) : PlayResult
    data class Unavailable(val message: String) : PlayResult
    data class NotFound(val message: String) : PlayResult
}

object PlayApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun readError(response: HttpResponse): PlayErrorBody {
        return try {
            response.body<PlayErrorBody>()
        } catch (e: Exception) {
            PlayErrorBody()
        }
    }

    // Memutar episode: server memotong 1 token kalau episode terkunci dan akun bukan premium.
    suspend fun play(accessToken: String, episodeId: String): PlayResult {
        val response = client.post("$PLAY_BASE_URL/episodes/$episodeId/play") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        val code = response.status.value
        return when {
            code in 200..299 -> PlayResult.Success(response.body())
            code == 402 -> {
                val err = readError(response)
                PlayResult.NoTokens(err.message.ifBlank { "Token kamu habis." })
            }
            code == 404 -> {
                val err = readError(response)
                if (err.code == "unavailable") {
                    PlayResult.Unavailable(err.message.ifBlank { "Video belum tersedia." })
                } else {
                    PlayResult.NotFound(err.message.ifBlank { "Episode tidak ditemukan." })
                }
            }
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            else -> throw ApiException("Gagal memproses (kode $code).", code)
        }
    }

    // Menyimpan progres tonton (detik). Hanya 401 yang dilempar supaya token bisa diperpanjang;
    // galat lain diabaikan karena progres hanya pelengkap (misalnya 409 kalau belum diputar).
    suspend fun saveProgress(
        accessToken: String,
        episodeId: String,
        progressSeconds: Int,
        durationSeconds: Int,
    ) {
        val response = client.put("$PLAY_BASE_URL/episodes/$episodeId/progress") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(ProgressBody(progressSeconds, durationSeconds))
        }
        if (response.status.value == 401) {
            throw ApiException("Sesi habis, silakan masuk lagi.", 401)
        }
    }
}
