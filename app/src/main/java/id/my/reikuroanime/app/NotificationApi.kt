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
    val category: String = "other",
    val actor: NotifActor? = null,
    val commentThread: List<String>? = null,
    val chatMessageId: Long? = null,
)

@Serializable
data class NotifActor(
    val publicId: Int,
    val avatarUrl: String? = null,
)

@Serializable
data class NotifUnread(
    val system: Int = 0,
    val update: Int = 0,
    val other: Int = 0,
)

@Serializable
data class NotificationListResponse(
    val status: String,
    val unreadCount: Int = 0,
    val unread: NotifUnread = NotifUnread(),
    val hasMore: Boolean = false,
    val items: List<NotificationItem> = emptyList(),
)

@Serializable
data class NotificationReadBody(
    val ids: List<String>? = null,
    val category: String? = null,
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

    suspend fun getNotifications(
        accessToken: String,
        limit: Int = 30,
        category: String? = null,
        before: String? = null,
    ): NotificationListResponse {
        val response = client.get("$NOTIF_BASE_URL/me/notifications") {
            parameter("limit", limit)
            if (category != null) parameter("category", category)
            if (before != null) parameter("before", before)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    // Tanpa ids: tandai semua (dalam kategori bila diisi). Hasil: jumlah yang berubah.
    suspend fun markRead(accessToken: String, ids: List<String>? = null, category: String? = null): Int {
        val response = client.post("$NOTIF_BASE_URL/me/notifications/read") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            if (ids != null || category != null) {
                contentType(ContentType.Application.Json)
                setBody(NotificationReadBody(ids, category))
            }
        }
        authCheck(response)
        return response.body<NotificationReadResponse>().updated
    }

    suspend fun deleteOne(accessToken: String, id: String) {
        val response = client.delete("$NOTIF_BASE_URL/me/notifications/$id") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
    }

    // Hapus semua notifikasi (dalam kategori bila diisi). Hasil: jumlah yang terhapus.
    suspend fun deleteAll(accessToken: String, category: String? = null): Int {
        val response = client.delete("$NOTIF_BASE_URL/me/notifications") {
            if (category != null) parameter("category", category)
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body<NotificationDeleteResponse>().deleted
    }
}
