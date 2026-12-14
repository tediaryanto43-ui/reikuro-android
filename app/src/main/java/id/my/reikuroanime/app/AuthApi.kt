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
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val AUTH_BASE_URL = "https://api.reikuroanime.my.id"

@Serializable
data class Credentials(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshBody(
    val refreshToken: String,
)

@Serializable
data class GoogleBody(
    val idToken: String,
)

@Serializable
data class SessionResponse(
    val status: String = "",
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long = 0,
)

@Serializable
data class Account(
    val id: String,
    val publicId: Int = 0,
    val email: String,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val emailVerified: Boolean = false,
    val roles: List<String> = emptyList(),
)

@Serializable
data class MeResponse(
    val status: String = "",
    val account: Account,
)

@Serializable
data class ErrorResponse(
    val status: String = "",
    val message: String = "",
)

class ApiException(message: String, val code: Int = 0) : Exception(message)

object AuthApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private suspend fun errorMessage(response: HttpResponse): String {
        return try {
            val text = response.body<ErrorResponse>().message
            if (text.isNotBlank()) text else "Galat server (" + response.status.value + ")"
        } catch (e: Exception) {
            "Galat server (" + response.status.value + ")"
        }
    }

    private suspend fun authCall(path: String, email: String, password: String): SessionResponse {
        val response = client.post(AUTH_BASE_URL + path) {
            contentType(ContentType.Application.Json)
            setBody(Credentials(email, password))
        }
        if (!response.status.isSuccess()) {
            throw ApiException(errorMessage(response), response.status.value)
        }
        return response.body()
    }

    suspend fun register(email: String, password: String): SessionResponse =
        authCall("/auth/register", email, password)

    suspend fun login(email: String, password: String): SessionResponse =
        authCall("/auth/login", email, password)

    suspend fun google(idToken: String): SessionResponse {
        val response = client.post(AUTH_BASE_URL + "/auth/google") {
            contentType(ContentType.Application.Json)
            setBody(GoogleBody(idToken))
        }
        if (!response.status.isSuccess()) {
            throw ApiException(errorMessage(response), response.status.value)
        }
        return response.body()
    }

    suspend fun refresh(refreshToken: String): SessionResponse {
        val response = client.post(AUTH_BASE_URL + "/auth/refresh") {
            contentType(ContentType.Application.Json)
            setBody(RefreshBody(refreshToken))
        }
        if (!response.status.isSuccess()) {
            throw ApiException(errorMessage(response), response.status.value)
        }
        return response.body()
    }

    suspend fun me(accessToken: String): Account {
        val response = client.get(AUTH_BASE_URL + "/me") {
            header(HttpHeaders.Authorization, "Bearer " + accessToken)
        }
        if (!response.status.isSuccess()) {
            throw ApiException(errorMessage(response), response.status.value)
        }
        return response.body<MeResponse>().account
    }

    suspend fun logout(refreshToken: String) {
        try {
            client.post(AUTH_BASE_URL + "/auth/logout") {
                contentType(ContentType.Application.Json)
                setBody(RefreshBody(refreshToken))
            }
        } catch (e: Exception) {
            // Abaikan: token di memori tetap dihapus oleh pemanggil.
        }
    }
}
