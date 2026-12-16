package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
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

private const val REPORT_BASE_URL = "https://api.reikuroanime.my.id"

// Kategori laporan yang diterima server (POST /reports).
// SPAM dan INAPPROPRIATE khusus komentar (wajib commentId).
object ReportCategory {
    const val VIDEO_ERROR = "video_error"
    const val SUBTITLE_ERROR = "subtitle_error"
    const val WRONG_INFO = "wrong_info"
    const val SPAM = "spam"
    const val INAPPROPRIATE = "inappropriate"
}

// Isi POST /reports untuk laporan episode.
@Serializable
private data class ReportBody(
    val category: String,
    val episodeId: String,
)

// Isi POST /reports untuk laporan komentar.
@Serializable
private data class ReportCommentBody(
    val category: String,
    val commentId: String,
)

@Serializable
private data class ReportErrorBody(
    val message: String = "",
)

// Hasil mengirim laporan. Galat 401 dilempar sebagai ApiException.
sealed interface ReportResult {
    data object Sent : ReportResult
    data class Failed(val message: String) : ReportResult
}

object ReportApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun readMessage(response: HttpResponse): String {
        return try {
            response.body<ReportErrorBody>().message
        } catch (e: Exception) {
            ""
        }
    }

    // Mengirim laporan episode. Server meneruskannya ke Telegram dan email admin.
    suspend fun send(accessToken: String, category: String, episodeId: String): ReportResult {
        val response = client.post("$REPORT_BASE_URL/reports") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(ReportBody(category, episodeId))
        }
        val code = response.status.value
        return when {
            code in 200..299 -> ReportResult.Sent
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            code == 429 -> ReportResult.Failed("Terlalu banyak laporan, coba lagi nanti.")
            code == 400 || code == 404 -> {
                ReportResult.Failed(readMessage(response).ifBlank { "Laporan tidak bisa diproses." })
            }
            else -> ReportResult.Failed("Gagal mengirim laporan (kode $code).")
        }
    }

    // Mengirim laporan komentar (kategori SPAM atau INAPPROPRIATE).
    suspend fun sendComment(accessToken: String, category: String, commentId: String): ReportResult {
        val response = client.post("$REPORT_BASE_URL/reports") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(ReportCommentBody(category, commentId))
        }
        val code = response.status.value
        return when {
            code in 200..299 -> ReportResult.Sent
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            code == 429 -> ReportResult.Failed("Terlalu banyak laporan, coba lagi nanti.")
            code == 400 || code == 404 -> {
                ReportResult.Failed(readMessage(response).ifBlank { "Laporan tidak bisa diproses." })
            }
            else -> ReportResult.Failed("Gagal mengirim laporan (kode $code).")
        }
    }
}
