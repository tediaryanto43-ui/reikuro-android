package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val NOTIF_BASE_URL = "https://api.reikuroanime.my.id"

@Serializable
data class NotifAnime(
    val slug: String,
    val posterUrl: String? = null,
)

@Serializable
data class NotificationItem(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val readAt: String? = null,
    val createdAt: String,
    val anime: NotifAnime? = null,
    val episodeNumber: Int? = null,
)

@Serializable
data class NotificationListResponse(
    val status: String,
    val unreadCount: Int = 0,
    val items: List<NotificationItem> = emptyList(),
)

@Serializable
data class NotificationReadBody(
    val ids: List<String>,
)

@Serializable
data class NotificationReadResponse(
    val status: String,
    val updated: Int = 0,
)

@Serializable
data class NotificationDeleteResponse(
    val status: String,
    val deleted: Int = 0,
)

object NotificationApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    // Semua rute notifikasi butuh login: galat memakai ApiException agar 401 dikenali AuthGate.
    private fun authCheck(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        val message = when (code) {
            401 -> "Sesi habis, silakan masuk lagi."
            else -> "Gagal memproses (kode $code)."
        }
        throw ApiException(message, code)
    }

    suspend fun getNotifications(accessToken: String, limit: Int = 30): NotificationListResponse {
        val response = client.get("$NOTIF_BASE_URL/me/notifications") {
            parameter("limit", limit)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    // ids kosong (null) = tandai SEMUA dibaca. Hasil: jumlah yang berubah.
    suspend fun markRead(accessToken: String, ids: List<String>? = null): Int {
        val response = client.post("$NOTIF_BASE_URL/me/notifications/read") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            if (ids != null) {
                contentType(ContentType.Application.Json)
                setBody(NotificationReadBody(ids))
            }
        }
        authCheck(response)
        return response.body<NotificationReadResponse>().updated
    }

    // Hapus semua notifikasi akun ini. Hasil: jumlah yang terhapus.
    suspend fun deleteAll(accessToken: String): Int {
        val response = client.delete("$NOTIF_BASE_URL/me/notifications") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<NotificationDeleteResponse>().deleted
    }
}
