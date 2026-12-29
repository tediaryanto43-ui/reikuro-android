package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val PROFILE_BASE_URL = "https://api.reikuroanime.my.id"

// Lencana yang sudah dimiliki (dari GET /me/exp).
@Serializable
data class ProfileBadge(
    val name: String,
    val description: String? = null,
    val iconUrl: String? = null,
    val levelRequired: Int = 0,
    val awardedAt: String? = null,
)

// Lencana berikutnya yang belum dimiliki.
@Serializable
data class ProfileNextBadge(
    val name: String,
    val levelRequired: Int = 0,
)

// Gelar aktif akun (dari GET /me/exp).
@Serializable
data class ProfileActiveTitle(
    val id: Int = 1,
    val slug: String = "",
    val name: String = "",
    val levelMin: Int = 1,
    val levelMax: Int = 1,
)

// Jawaban GET /me/exp. expToNext dan expForNextLevel kosong kalau sudah level tertinggi.
@Serializable
data class ProfileExpResponse(
    val status: String = "",
    val totalExp: Long = 0,
    val level: Int = 1,
    val maxLevel: Int = 999999,
    val expForCurrentLevel: Long = 0,
    val expForNextLevel: Long? = null,
    val currentLevelExp: Long = 0,
    val expToNext: Long? = null,
    val percent: Double = 0.0,
    val isMaxLevel: Boolean = false,
    val activeTitle: ProfileActiveTitle? = null,
    val developer: Boolean = false,
    val badges: List<ProfileBadge> = emptyList(),
    val nextBadge: ProfileNextBadge? = null,
)

// Jawaban POST /me/checkin. rewarded = false berarti hari ini sudah check-in.
@Serializable
data class ProfileCheckinResponse(
    val status: String = "",
    val rewarded: Boolean = false,
    val expGained: Int = 0,
    val totalExp: Long = 0,
    val level: Int = 1,
    val leveledUp: Boolean = false,
)

// Jawaban GET /me/access lengkap (termasuk tanggal akhir premium).
@Serializable
data class ProfileAccessResponse(
    val status: String = "",
    val tokenBalance: Int = 0,
    val premiumActive: Boolean = false,
    val premiumExpiresAt: String? = null,
)

object ProfileApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    // Semua rute profil butuh login: galat memakai ApiException agar 401 dikenali AuthGate.
    private fun authCheck(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        val message = when (code) {
            401 -> "Sesi habis, silakan masuk lagi."
            else -> "Gagal memproses (kode $code)."
        }
        throw ApiException(message, code)
    }

    suspend fun getExp(accessToken: String): ProfileExpResponse {
        val response = client.get("$PROFILE_BASE_URL/me/exp") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    suspend fun getAccess(accessToken: String): ProfileAccessResponse {
        val response = client.get("$PROFILE_BASE_URL/me/access") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }

    suspend fun checkin(accessToken: String): ProfileCheckinResponse {
        val response = client.post("$PROFILE_BASE_URL/me/checkin") {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        authCheck(response)
        return response.body()
    }
}
