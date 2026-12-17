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

    // Memuat satu halaman komentar utama (20 per halaman, tanpa login). Null kalau gagal.
    suspend fun load(episodeId: String, page: Int): CommentPage? {
        return try {
            val response = client.get("$COMMENT_BASE_URL/episodes/$episodeId/comments?page=$page&limit=20")
            if (response.status.value !in 200..299) return null
            val b = response.body<CommentPageBody>()
            CommentPage(b.page, b.total, b.items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    // Memuat balasan satu komentar (tanpa login). Null kalau gagal.
    suspend fun replies(commentId: String): List<CommentItem>? {
        return try {
            val response = client.get("$COMMENT_BASE_URL/comments/$commentId/replies")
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
}
