package id.my.reikuroanime.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SHARE_BASE_URL = "https://api.reikuroanime.my.id"

// Jawaban GET /share-info (tanpa login). apkUrl null = belum diisi.
@Serializable
private data class ShareInfoBody(
    val apkUrl: String? = null,
)

// Isi POST /episodes/:id/share. Dikirim sebagai {}.
@Serializable
private data class ShareBody(
    val platform: String? = null,
)

object ShareApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    // Link APK untuk teks Share. Null kalau kosong atau gagal diambil.
    suspend fun getShareInfo(): String? {
        return try {
            val response = client.get("$SHARE_BASE_URL/share-info")
            if (response.status.value !in 200..299) return null
            val link = response.body<ShareInfoBody>().apkUrl?.trim()
            if (link.isNullOrEmpty()) null else link
        } catch (e: Exception) {
            null
        }
    }

    // Mencatat share. Semua galat (401, 429, jaringan) diabaikan.
    suspend fun recordShare(accessToken: String, episodeId: String) {
        try {
            client.post("$SHARE_BASE_URL/episodes/$episodeId/share") {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
                contentType(ContentType.Application.Json)
                setBody(ShareBody())
            }
        } catch (e: Exception) {
        }
    }
}

private val ShareCard = Color(0xFF1A1E26)
private val ShareSoft = Color(0xFFB0B0B0)

// Pil "Share" di bawah video. Gaya sama dengan QualityPill.
@Composable
fun SharePill(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(ShareCard)
            .clickable(enabled = enabled) { onClick() }
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            val sw = 1.8.dp.toPx()
            val p1 = Offset(w * 0.22f, h * 0.50f)
            val p2 = Offset(w * 0.78f, h * 0.20f)
            val p3 = Offset(w * 0.78f, h * 0.80f)
            drawLine(ShareSoft, p1, p2, sw, StrokeCap.Round)
            drawLine(ShareSoft, p1, p3, sw, StrokeCap.Round)
            drawCircle(ShareSoft, radius = w * 0.17f, center = p1)
            drawCircle(ShareSoft, radius = w * 0.17f, center = p2)
            drawCircle(ShareSoft, radius = w * 0.17f, center = p3)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Share",
            color = ShareSoft,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
