package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.get
import io.ktor.client.request.delete
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

@Serializable
data class ChatAuthor(
    val publicId: Long = 0, val displayName: String = "Pengguna", val avatarUrl: String? = null,
    val level: Int = 1, val titleName: String? = null, val developer: Boolean = false,
    val premium: Boolean = false,
    val decoBorder: String? = null, val decoName: String? = null,
)

@Serializable
data class ChatReactor(val publicId: Long = 0, val name: String = "Pengguna", val avatarUrl: String? = null,
    val emoji: String = "", val mine: Boolean = false)

@Serializable
data class ChatReactors(val items: List<ChatReactor> = emptyList())

@Serializable
data class ChatReply(val id: Long? = null, val name: String? = null, val body: String = "")

@Serializable
data class ChatMessage(
    val id: Long = 0, val kind: String = "text", val body: String = "", val deleted: Boolean = false,
    val createdAt: String = "", val reply: ChatReply? = null, val author: ChatAuthor = ChatAuthor(),
    val giveaway: ChatGiveaway? = null, val myClaim: Boolean = false,
    val voice: ChatVoiceInfo? = null,
    val pinned: Boolean = false, val reactions: Map<String, Int> = emptyMap(), val myReaction: String? = null,
)

@Serializable
data class ChatSanction(val kind: String = "", val until: String? = null)

@Serializable
data class ChatMe(val developer: Boolean = false, val sanction: ChatSanction? = null)

@Serializable
data class ChatPage(
    val hasMore: Boolean = false, val items: List<ChatMessage> = emptyList(),
    val online: Int = 0, val me: ChatMe = ChatMe(),
    val pinned: ChatMessage? = null, val emojis: List<String> = emptyList(),
)

@Serializable
data class ChatLast(val name: String = "Pengguna", val avatarUrl: String? = null, val body: String = "", val decoBorder: String? = null, val decoName: String? = null)

@Serializable
data class ChatSummary(val online: Int = 0, val last: ChatLast? = null)

@Serializable
data class ChatEvent(
    val type: String = "", val count: Int = 0, val message: ChatMessage? = null, val ids: List<Long> = emptyList(),
)

@Serializable
private data class ChatSendBody(val body: String, val replyTo: Long? = null)

@Serializable
private data class ChatReactBody(val emoji: String?)

@Serializable
private data class ChatReportBody(val reason: String)

@Serializable
private data class ChatAuthBody(val type: String, val token: String)

@Serializable
private data class ChatError(val message: String = "")

object ChatApi {
    private const val BASE = "https://api.reikuroanime.my.id"
    private const val SOCKET = "wss://api.reikuroanime.my.id/chat/ws"
    private val parser = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = HttpClient(OkHttp) {
        engine { config { pingInterval(30, TimeUnit.SECONDS) } }
        install(ContentNegotiation) { json(parser) }
        install(WebSockets)
    }

    private suspend fun check(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        val server = try {
            response.body<ChatError>().message
        } catch (e: Exception) {
            ""
        }
        throw ApiException(server.ifBlank { "Gagal (kode " + code + ")." }, code)
    }

    suspend fun page(token: String, before: Long?): ChatPage {
        val response = client.get(BASE + "/chat/messages") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            if (before != null) parameter("before", before)
        }
        check(response)
        return response.body<ChatPage>()
    }

    suspend fun summary(token: String): ChatSummary {
        val response = client.get(BASE + "/chat/summary") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ChatSummary>()
    }

    suspend fun send(token: String, text: String, replyTo: Long?) {
        val response = client.post(BASE + "/chat/messages") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(ChatSendBody(text, replyTo))
        }
        check(response)
    }

    suspend fun mod(token: String, action: String, body: JsonObject) {
        val response = client.post(BASE + "/chat/mod/" + action) {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        check(response)
    }

    suspend fun history(token: String, publicId: Long): ChatHistory {
        val response = client.get(BASE + "/chat/mod/history/" + publicId) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ChatHistory>()
    }

    suspend fun remove(token: String, id: Long) {
        val response = client.delete(BASE + "/chat/messages/" + id) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
    }

    suspend fun reactors(token: String, id: Long): List<ChatReactor> {
        val response = client.get(BASE + "/chat/messages/" + id + "/reactions") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ChatReactors>().items
    }

    suspend fun react(token: String, id: Long, emoji: String?) {
        val response = client.put(BASE + "/chat/messages/" + id + "/reaction") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(ChatReactBody(emoji))
        }
        check(response)
    }

    suspend fun report(token: String, id: Long, reason: String) {
        val response = client.post(BASE + "/chat/messages/" + id + "/report") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(ChatReportBody(reason))
        }
        check(response)
    }

    suspend fun giveawayMe(token: String): ChatGiveawayMe {
        val response = client.get(BASE + "/chat/giveaway/me") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ChatGiveawayMe>()
    }

    suspend fun giveawayCreate(token: String, body: ChatGiveawayBody) {
        val response = client.post(BASE + "/chat/giveaway") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        check(response)
    }

    suspend fun claim(token: String, id: Long) {
        val response = client.post(BASE + "/chat/giveaway/" + id + "/claim") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
    }

    suspend fun claimers(token: String, id: Long): List<ChatClaimer> {
        val response = client.get(BASE + "/chat/giveaway/" + id + "/claims") {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ChatClaimers>().items
    }

    suspend fun sendVoice(token: String, data: ByteArray, wave: String, replyTo: Long?) {
        val response = client.post(BASE + "/chat/voice") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            parameter("wave", wave)
            if (replyTo != null) parameter("replyTo", replyTo)
            contentType(ContentType("audio", "mp4"))
            setBody(data)
        }
        check(response)
    }

    suspend fun voiceFile(token: String, id: Long): ByteArray {
        val response = client.get(BASE + "/chat/voice/" + id) {
            header(HttpHeaders.Authorization, "Bearer " + token)
        }
        check(response)
        return response.body<ByteArray>()
    }

    // Berjalan sampai sambungan ditutup server atau dibatalkan.
    suspend fun listen(token: String, onEvent: (ChatEvent) -> Unit) {
        client.webSocket(SOCKET) {
            send(Frame.Text(parser.encodeToString(ChatAuthBody.serializer(), ChatAuthBody("auth", token))))
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val event = try {
                        parser.decodeFromString(ChatEvent.serializer(), frame.readText())
                    } catch (e: Exception) {
                        null
                    }
                    if (event != null) onEvent(event)
                }
            }
        }
    }
}

@Serializable
data class ChatVoiceInfo(val durationMs: Int = 0, val wave: List<Int> = emptyList())
