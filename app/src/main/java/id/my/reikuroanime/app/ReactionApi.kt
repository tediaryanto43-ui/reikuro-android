package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val REACTION_BASE_URL = "https://api.reikuroanime.my.id"

// Nilai reaksi yang diterima server.
object ReactionType {
    const val LIKE = "like"
    const val DISLIKE = "dislike"
}

// Jawaban GET /episodes/:id/stats (kolom lain diabaikan).
@Serializable
private data class StatsBody(
    val likes: Int = 0,
    val dislikes: Int = 0,
)

// Jawaban GET /episodes/:id/reaction. reaction null = belum memilih.
@Serializable
private data class MineBody(
    val reaction: String? = null,
)

// Isi PUT /episodes/:id/reaction.
@Serializable
private data class ReactionSetBody(
    val reaction: String,
)

// Jumlah suka, tidak suka, dan pilihan pengguna (null = belum memilih).
data class ReactionState(
    val likes: Int,
    val dislikes: Int,
    val mine: String?,
)

// Hasil mengubah reaksi. Galat 401 dilempar sebagai ApiException.
sealed interface ReactionResult {
    data object Done : ReactionResult
    data class Failed(val message: String) : ReactionResult
}

object ReactionApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    // Memuat jumlah dan pilihan saya. Hasil null kalau gagal (selain 401).
    suspend fun load(accessToken: String, episodeId: String): ReactionState? {
        try {
            val statsResponse = client.get("$REACTION_BASE_URL/episodes/$episodeId/stats")
            if (statsResponse.status.value !in 200..299) return null
            val stats = statsResponse.body<StatsBody>()
            val mineResponse = client.get("$REACTION_BASE_URL/episodes/$episodeId/reaction") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            val mineCode = mineResponse.status.value
            if (mineCode == 401) throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            if (mineCode !in 200..299) return null
            val mine = mineResponse.body<MineBody>()
            return ReactionState(stats.likes, stats.dislikes, mine.reaction)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            return null
        }
    }

    private fun toResult(code: Int): ReactionResult {
        return when {
            code in 200..299 -> ReactionResult.Done
            code == 401 -> throw ApiException("Sesi habis, silakan masuk lagi.", 401)
            code == 404 -> ReactionResult.Failed("Episode tidak ditemukan.")
            else -> ReactionResult.Failed("Gagal menyimpan pilihan (kode $code).")
        }
    }

    // Memilih suka atau tidak suka (menggantikan pilihan lama).
    suspend fun set(accessToken: String, episodeId: String, reaction: String): ReactionResult {
        return try {
            val response = client.put("$REACTION_BASE_URL/episodes/$episodeId/reaction") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(ReactionSetBody(reaction))
            }
            toResult(response.status.value)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            ReactionResult.Failed("Tidak bisa terhubung ke server.")
        }
    }

    // Membatalkan pilihan.
    suspend fun clear(accessToken: String, episodeId: String): ReactionResult {
        return try {
            val response = client.delete("$REACTION_BASE_URL/episodes/$episodeId/reaction") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
            toResult(response.status.value)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            ReactionResult.Failed("Tidak bisa terhubung ke server.")
        }
    }
}
