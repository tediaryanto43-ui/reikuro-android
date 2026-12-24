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
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val BACKGROUND_API_URL = "https://api.reikuroanime.my.id"

@Serializable
data class ProfileBackground(
    val id: String,
    val name: String = "",
    val kind: String = "image",
    val url: String = "",
    val locked: Boolean = false,
)

// selectedId null berarti Original.
@Serializable
data class BackgroundList(
    val status: String = "",
    val premium: Boolean = false,
    val selectedId: String? = null,
    val backgrounds: List<ProfileBackground> = emptyList(),
)

// Tanpa nilai bawaan supaya null (Original) tetap dikirim.
@Serializable
data class BackgroundChoice(val backgroundId: String?)

object BackgroundApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun read(response: HttpResponse): BackgroundList {
        val code = response.status.value
        if (code in 200..299) return response.body<BackgroundList>()
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        val serverMessage = try {
            response.body<EditProfileError>().message
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ""
        }
        throw ApiException(serverMessage.ifBlank { "Gagal memproses (kode $code)." }, code)
    }

    suspend fun list(accessToken: String): BackgroundList {
        val response = client.get("$BACKGROUND_API_URL/me/backgrounds") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        return read(response)
    }

    suspend fun select(accessToken: String, backgroundId: String?): BackgroundList {
        val response = client.put("$BACKGROUND_API_URL/me/background") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(BackgroundChoice(backgroundId))
        }
        return read(response)
    }
}
