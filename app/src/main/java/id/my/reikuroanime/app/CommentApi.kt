package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val COMMENT_BASE_URL = "https://api.reikuroanime.my.id"

// Penulis komentar. titleId dan titleName null kalau belum memilih gelar.
@Serializable
data class CommentAuthor(
    val id: String,
    val displayName: String = "Pengguna",
    val avatarUrl: String? = null,
    val level: Int = 1,
    val publicId: Int? = null,
    val titleId: Int? = null,
    val titleName: String? = null,
    val developer: Boolean = false,
    val background: ProfileBackground? = null,
    val borderCode: String? = null,
    val nameEffect: String? = null,
)

// Satu penyuka komentar (server mengirim maksimal 3 yang terbaru).
@Serializable
data class CommentLiker(
    val id: String,
    val displayName: String = "Pengguna",
    val avatarUrl: String? = null,
)

// Satu komentar atau balasan. createdAt berbentuk ISO 8601 UTC.
@Serializable
data class CommentItem(
    val id: String,
    val episodeId: String,
    val parentId: String? = null,
    val body: String,
    val createdAt: String,
    val edited: Boolean = false,
    val replyCount: Int = 0,
    val depth: Int = 0,
    val likeCount: Int = 0,
    val likedByMe: Boolean = false,
    val likers: List<CommentLiker> = emptyList(),
    val author: CommentAuthor,
)

// Satu halaman komentar utama (terbaru dulu).
data class CommentPage(
    val page: Int,
    val total: Int,
    val items: List<CommentItem>,
)

@Serializable
private data class CommentPageBody(
    val page: Int = 1,
    val total: Int = 0,
    val items: List<CommentItem> = emptyList(),
)

@Serializable
private data class CommentRepliesBody(
    val items: List<CommentItem> = emptyList(),
)

@Serializable
private data class CommentOneBody(
    val comment: CommentItem,
)

@Serializable
private data class CommentLikeBody(
    val likeCount: Int = 0,
)

@Serializable
private data class CommentErrorBody(
    val message: String = "",
)

// Isi POST /episodes/:id/comments. parentId kosong = komentar utama.
@Serializable
private data class CommentSendBody(
    val body: String,
    val parentId: String? = null,
)

// Isi PATCH /comments/:id.
@Serializable
private data class CommentEditBody(
    val body: String,
)

// Hasil mengirim komentar. Galat 401 dilempar sebagai ApiException.
sealed interface CommentPostResult {
    data class Done(val comment: CommentItem) : CommentPostResult
    data class Failed(val message: String) : CommentPostResult
}

// Hasil mengubah komentar. Galat 401 dilempar sebagai ApiException.
sealed interface CommentUpdateResult {
    data class Done(val comment: CommentItem) : CommentUpdateResult
    data class Failed(val message: String) : CommentUpdateResult
}

// Hasil menghapus komentar. Galat 401 dilempar sebagai ApiException.
sealed interface CommentDeleteResult {
    data object Done : CommentDeleteResult
    data class Failed(val message: String) : CommentDeleteResult
}

// Hasil suka atau batal suka. Done membawa jumlah suka terbaru dari server.
// Galat 401 dilempar sebagai ApiException.
sealed interface CommentLikeResult {
    data class Done(val likeCount: Int) : CommentLikeResult
    data class Failed(val message: String) : CommentLikeResult
}

object CommentApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun readMessage(response: HttpResponse, fallback: String): String {
        return try {
            response.body<CommentErrorBody>().message.ifBlank { fallback }
        } catch (e: Exception) {
            fallback
        }
    }

    // Memuat satu halaman komentar utama (20 per halaman). Null kalau gagal.
    // accessToken boleh null; kalau ada, server mengisi likedByMe.
    suspend fun load(episodeId: String, page: Int, accessToken: String? = null): CommentPage? {
        return try {
            val response = client.get("$COMMENT_BASE_URL/episodes/$episodeId/comments?page=$page&limit=20") {
                if (accessToken != null) {
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                }
            }
            if (response.status.value !in 200..299) return null
            val b = response.body<CommentPageBody>()
            CommentPage(b.page, b.total, b.items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    // Memuat balasan satu komentar. Null kalau gagal.
    // accessToken boleh null; kalau ada, server mengisi likedByMe.
    suspend fun replies(commentId: String, accessToken: String? = null): List<CommentItem>? {
        return try {
            val response = client.get("$COMMENT_BASE_URL/comments/$commentId/replies") {
                if (accessToken != null) {
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                }
            }
            if (response.status.value !in 200..299) return null
            response.body<CommentRepliesBody>().items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    // Mengirim komentar utama (parentId null) atau balasan.
    suspend fun post(
        accessToken: String,
        episodeId: String,
        text: String,
        parentId: String?,
    ): CommentPostResult {
        return try {
            val response = client.post("$COMMENT_BASE_URL/episodes/$episodeId/comments") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(CommentSendBody(text, parentId))
            }
            val code = response.status.value
            when {
                code in 200..299 -> CommentPostResult.Done(response.body<CommentOneBody>().comment)
                code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
                code == 400 || code == 403 || code == 404 || code == 429 ->
                    CommentPostResult.Failed(readMessage(response, "Komentar tidak bisa dikirim."))
                else -> CommentPostResult.Failed("Gagal mengirim komentar (kode $code).")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CommentPostResult.Failed("Tidak bisa terhubung ke server.")
        }
    }

    // Mengubah isi komentar milik sendiri. Balasan server memuat komentar terbaru.
    suspend fun update(accessToken: String, commentId: String, text: String): CommentUpdateResult {
        return try {
            val response = client.patch("$COMMENT_BASE_URL/comments/$commentId") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(CommentEditBody(text))
            }
            val code = response.status.value
            when {
                code in 200..299 -> CommentUpdateResult.Done(response.body<CommentOneBody>().comment)
                code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
                code == 400 || code == 403 || code == 404 ->
                    CommentUpdateResult.Failed(readMessage(response, "Komentar tidak bisa diubah."))
                else -> CommentUpdateResult.Failed("Gagal mengubah komentar (kode $code).")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CommentUpdateResult.Failed("Tidak bisa terhubung ke server.")
        }
    }

    // Menghapus komentar milik sendiri (balasannya ikut terhapus di server).
    suspend fun delete(accessToken: String, commentId: String): CommentDeleteResult {
        return try {
            val response = client.delete("$COMMENT_BASE_URL/comments/$commentId") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            val code = response.status.value
            when {
                code in 200..299 -> CommentDeleteResult.Done
                code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
                code == 403 || code == 404 ->
                    CommentDeleteResult.Failed(readMessage(response, "Komentar tidak bisa dihapus."))
                else -> CommentDeleteResult.Failed("Gagal menghapus komentar (kode $code).")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CommentDeleteResult.Failed("Tidak bisa terhubung ke server.")
        }
    }

    // Menyukai komentar (aman diulang). Server membatasi 60 suka baru per jam.
    suspend fun like(accessToken: String, commentId: String): CommentLikeResult {
        return try {
            val response = client.put("$COMMENT_BASE_URL/comments/$commentId/like") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            val code = response.status.value
            when {
                code in 200..299 -> CommentLikeResult.Done(response.body<CommentLikeBody>().likeCount)
                code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
                code == 400 || code == 404 || code == 429 ->
                    CommentLikeResult.Failed(readMessage(response, "Komentar tidak bisa disukai."))
                else -> CommentLikeResult.Failed("Gagal menyukai komentar (kode $code).")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CommentLikeResult.Failed("Tidak bisa terhubung ke server.")
        }
    }

    // Membatalkan suka (aman diulang).
    suspend fun unlike(accessToken: String, commentId: String): CommentLikeResult {
        return try {
            val response = client.delete("$COMMENT_BASE_URL/comments/$commentId/like") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            val code = response.status.value
            when {
                code in 200..299 -> CommentLikeResult.Done(response.body<CommentLikeBody>().likeCount)
                code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
                code == 400 || code == 404 ->
                    CommentLikeResult.Failed(readMessage(response, "Suka tidak bisa dibatalkan."))
                else -> CommentLikeResult.Failed("Gagal membatalkan suka (kode $code).")
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            CommentLikeResult.Failed("Tidak bisa terhubung ke server.")
        }
    }
}
