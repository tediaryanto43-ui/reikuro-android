package id.my.reikuroanime.app

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BlockedUser(val publicId: Long, val displayName: String = "Pengguna", val username: String? = null, val avatarUrl: String? = null)

@Serializable
data class BlockedPage(val hasMore: Boolean = false, val items: List<BlockedUser> = emptyList())

private object BlockedApi {
    private const val BASE = "https://api.reikuroanime.my.id"
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    suspend fun list(token: String, page: Int): BlockedPage {
        val response = client.get("$BASE/me/blocks?page=$page") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code !in 200..299) throw ApiException("Gagal memuat (kode $code).", code)
        return response.body<BlockedPage>()
    }

    suspend fun unblock(token: String, publicId: Long) {
        val response = client.delete("$BASE/users/$publicId/block") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        val code = response.status.value
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        if (code == 429) throw ApiException("Terlalu sering. Coba lagi nanti.", code)
        if (code !in 200..299) throw ApiException("Gagal membuka blokir (kode $code).", code)
    }
}

@Composable
fun BlockedScreen(authGate: AuthGate, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf(listOf<BlockedUser>()) }
    var hasMore by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableStateOf(0) }
    var ask by remember { mutableStateOf<BlockedUser?>(null) }
    var busyId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(tick) {
        loading = true
        error = null
        try {
            // Dihitung dari jumlah yang tampil, supaya tidak ada yang terlewat sesudah buka blokir.
            val page = users.size / 20 + 1
            val result = authGate.call { token -> BlockedApi.list(token, page) }
            users = (users + result.items).distinctBy { it.publicId }
            hasMore = result.hasMore
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
        loading = false
    }

    fun unblock(user: BlockedUser) {
        if (busyId != null) return
        busyId = user.publicId
        scope.launch {
            try {
                authGate.call { token -> BlockedApi.unblock(token, user.publicId) }
                users = users.filter { it.publicId != user.publicId }
                Toast.makeText(context, "Blokir dibuka", Toast.LENGTH_SHORT).show()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, pesanGalat(e), Toast.LENGTH_SHORT).show()
            }
            busyId = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(HomeBg)) {
        SettingsTopBar(title = "Akun diblokir", onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(users, key = { it.publicId }) { user ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(HomeCard).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RemoteImage(url = user.avatarUrl, modifier = Modifier.size(46.dp).clip(CircleShape))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(user.username?.let { "@$it" } ?: "ID ${user.publicId}", color = HomeDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(BlueTheme.Deep)
                            .clickable(enabled = busyId == null) { ask = user }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(if (busyId == user.publicId) "..." else "Buka Blokir", color = BlueTheme.Ice, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                val err = error
                Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (loading) {
                        CircularProgressIndicator(color = BlueTheme.Cyan)
                    } else if (err != null) {
                        Text("Gagal memuat: $err", color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
                        TextButton(onClick = { tick += 1 }) { Text("Coba lagi", color = BlueTheme.Cyan) }
                    } else if (hasMore) {
                        TextButton(onClick = { tick += 1 }) { Text("Muat lagi", color = BlueTheme.Cyan) }
                    } else if (users.isEmpty()) {
                        Text("Belum ada akun yang diblokir.", color = HomeDim, fontSize = 14.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    ask?.let { user ->
        AlertDialog(
            onDismissRequest = { ask = null },
            containerColor = BlueTheme.BgAlt,
            titleContentColor = Color.White,
            textContentColor = BlueTheme.Soft,
            title = { Text("Buka blokir?", fontWeight = FontWeight.Bold) },
            text = { Text("${user.displayName} bisa membuka profil Anda lagi. Ikuti dan Love tidak dipulihkan.") },
            confirmButton = {
                TextButton(onClick = { ask = null; unblock(user) }) { Text("Buka Blokir", color = BlueTheme.Cyan, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { ask = null }) { Text("Batal", color = HomeDim) } }
        )
    }
}
