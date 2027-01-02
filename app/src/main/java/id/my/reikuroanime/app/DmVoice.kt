package id.my.reikuroanime.app

import androidx.compose.runtime.Composable
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import java.util.UUID

private const val VOICE_BASE = "https://api.reikuroanime.my.id"
private val voiceClient = HttpClient(OkHttp)

@Composable
fun DmVoice(authGate: AuthGate, id: String, media: MsgMedia) {
    ChatVoicePlayer.authGate = authGate
    // Nomor negatif supaya tidak bentrok dengan suara Chat Global.
    val key = -(id.hashCode().toLong() and 0xffffffffL) - 1
    ChatVoicePlayer.sources[key] = { token ->
        val response = voiceClient.get(VOICE_BASE + "/dm/media/" + id) { header(HttpHeaders.Authorization, "Bearer " + token) }
        if (response.status.value !in 200..299) throw ApiException("Pesan suara tidak tersedia.", response.status.value)
        response.body<ByteArray>()
    }
    ChatVoiceBubble(key, ChatVoiceInfo(media.durationMs ?: 0, media.wave))
}

@Composable
fun rememberDmRecorder(authGate: AuthGate, publicId: Int, replyTo: String?, onSent: () -> Unit): ChatRecorder {
    val rec = rememberChatRecorder(authGate, { null }, onSent)
    rec.pausable = true
    rec.send = { token, bytes, wave ->
        val clientId = UUID.randomUUID().toString()
        val response = voiceClient.post(VOICE_BASE + "/users/" + publicId + "/media/voice") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            parameter("wave", wave)
            parameter("clientId", clientId)
            if (rec.once) parameter("once", "1")
            if (replyTo != null) parameter("replyTo", replyTo)
            contentType(ContentType("audio", "mp4"))
            setBody(bytes)
        }
        val code = response.status.value
        if (code !in 200..299) throw ApiException("Gagal mengirim pesan suara.", code)
    }
    return rec
}
