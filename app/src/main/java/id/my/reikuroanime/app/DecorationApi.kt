package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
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
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val DECORATION_URL = "https://api.reikuroanime.my.id"

@Serializable
data class DecorationItem(
    val code: String = "",
    val category: String = "",
    val name: String = "",
    val description: String = "",
    val rarity: String = "",
    val price: Int = 0,
    val group: String? = null,
    val owned: Boolean = false,
    val equipped: Boolean = false,
)

@Serializable
data class DecorationList(val balance: Long = 0, val items: List<DecorationItem> = emptyList())

@Serializable
data class DecorationEquip(val category: String, val code: String?)

object DecorationApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private suspend fun check(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        val message = try {
            response.body<EditProfileError>().message
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ""
        }
        throw ApiException(message.ifBlank { "Gagal memproses (kode $code)." }, code)
    }

    suspend fun list(token: String): DecorationList {
        val response = client.get("$DECORATION_URL/me/decorations") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        check(response)
        return response.body()
    }

    suspend fun buy(token: String, code: String) {
        check(client.post("$DECORATION_URL/me/decorations/$code/buy") {
            header(HttpHeaders.Authorization, "Bearer $token")
        })
    }

    suspend fun equip(token: String, category: String, code: String?) {
        check(client.put("$DECORATION_URL/me/decorations/equip") {
            header(HttpHeaders.Authorization, "Bearer $token")
            contentType(ContentType.Application.Json)
            setBody(DecorationEquip(category, code))
        })
    }

    // ID 8 angka dari GET /me.
    suspend fun publicId(token: String): Int {
        val response = client.get("$DECORATION_URL/me") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        check(response)
        return find(response.body<JsonElement>()) ?: 0
    }

    private fun find(element: JsonElement): Int? {
        if (element !is JsonObject) return null
        (element["publicId"] as? JsonPrimitive)?.content?.toIntOrNull()?.let { return it }
        return element.values.firstNotNullOfOrNull { find(it) }
    }
}
