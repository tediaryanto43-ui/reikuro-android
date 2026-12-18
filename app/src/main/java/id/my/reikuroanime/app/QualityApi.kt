package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

private const val QUALITY_BASE_URL = "https://api.reikuroanime.my.id"

// Jawaban GET /episodes/:id/qualities.
// qualities: resolusi aktif (angka naik). hasAuto: ada sumber HLS aktif untuk mode Auto.
@Serializable
data class QualityList(
    val status: String = "",
    val qualities: List<Int> = emptyList(),
    val hasAuto: Boolean = false,
)

// Satu sumber video. kind: "hls" atau "mp4". maxHeight hanya untuk HLS pilihan manual.
@Serializable
data class QualitySource(
    val kind: String = "",
    val url: String = "",
    val maxHeight: Int? = null,
)

// Jawaban 200 dari POST /episodes/:id/source.
// resolution dari server bisa "auto" atau angka, jadi dibaca sebagai JsonPrimitive.
@Serializable
data class QualitySourceResponse(
    val status: String = "",
    val resolution: JsonPrimitive? = null,
    val sources: List<QualitySource> = emptyList(),
) {
    val resolutionText: String
        get() = resolution?.content ?: ""
}

@Serializable
private data class QualityErrorBody(
    val message: String = "",
    val code: String = "",
)

// Hasil meminta sumber. Galat 401 dan galat lain dilempar sebagai ApiException.
sealed interface QualitySourceResult {
    data class Success(val data: QualitySourceResponse) : QualitySourceResult
    data class NotUnlocked(val message: String) : QualitySourceResult
    data class Unavailable(val code: String, val message: String) : QualitySourceResult
}

object QualityApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun readError(response: HttpResponse): QualityErrorBody {
        return try {
            response.body<QualityErrorBody>()
        } catch (e: Exception) {
            QualityErrorBody()
        }
    }

    // Daftar resolusi yang tersedia. Episode tanpa data kualitas (404) dianggap kosong,
    // supaya episode lama tetap diputar dengan cara lama tanpa pil Quality.
    suspend fun qualities(accessToken: String, episodeId: String): QualityList {
        val response = client.get("$QUALITY_BASE_URL/episodes/$episodeId/qualities") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        val code = response.status.value
        return when {
            code in 200..299 -> response.body()
            code == 404 -> QualityList()
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            else -> throw ApiException("Gagal memproses (kode $code).", code)
        }
    }

    // Meminta sumber video. resolution null = Auto, selain itu 360/480/720/1080.
    // Tidak memotong token dan tidak menambah view (aman dipanggil berulang).
    suspend fun source(
        accessToken: String,
        episodeId: String,
        resolution: Int?,
    ): QualitySourceResult {
        val value = if (resolution == null) "\"auto\"" else resolution.toString()
        val response = client.post("$QUALITY_BASE_URL/episodes/$episodeId/source") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody("{\"resolution\":$value}")
        }
        val code = response.status.value
        return when {
            code in 200..299 -> QualitySourceResult.Success(response.body())
            code == 403 -> {
                val err = readError(response)
                QualitySourceResult.NotUnlocked(err.message.ifBlank { "Episode belum dibuka." })
            }
            code == 404 -> {
                val err = readError(response)
                QualitySourceResult.Unavailable(
                    err.code.ifBlank { "not_found" },
                    err.message.ifBlank { "Video belum tersedia." },
                )
            }
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            else -> throw ApiException("Gagal memproses (kode $code).", code)
        }
    }
}
