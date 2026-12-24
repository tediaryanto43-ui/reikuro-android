package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val WARNING_URL = "https://api.reikuroanime.my.id"

@Serializable
data class UserWarning(
    val id: String = "",
    val kind: String = "",
    val reason: String = "",
    val createdAt: String = "",
)

@Serializable
data class WarningEnvelope(
    val status: String = "",
    val warnings: List<UserWarning> = emptyList(),
)

object WarningApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private fun check(code: Int) {
        if (code in 200..299) return
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        throw ApiException("Gagal memproses (kode $code).", code)
    }

    suspend fun list(accessToken: String): List<UserWarning> {
        val response = client.get("$WARNING_URL/me/warnings") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        check(response.status.value)
        return response.body<WarningEnvelope>().warnings
    }

    suspend fun markRead(accessToken: String, id: String) {
        val response = client.post("$WARNING_URL/me/warnings/$id/read") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        check(response.status.value)
    }
}
