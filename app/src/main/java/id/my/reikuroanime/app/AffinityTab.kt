package id.my.reikuroanime.app

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.cos
import kotlin.math.sin

@Serializable
data class AfPerson(
    val publicId: Int = 0,
    val displayName: String = "Pengguna",
    val avatarUrl: String? = null,
    val level: Int = 1,
    val titleName: String? = null,
    val developer: Boolean = false,
    val premium: Boolean = false,
    val borderCode: String? = null,
    val nameEffect: String? = null,
)

@Serializable
data class AfItem(val id: String, val category: String = "", val status: String = "", val outgoing: Boolean = false, val person: AfPerson = AfPerson())

@Serializable
data class AfData(val isMe: Boolean = false, val connected: Int = 0, val items: List<AfItem> = emptyList(), val incoming: List<AfItem> = emptyList())

@Serializable
data class AfCandidate(val affinityId: String? = null, val category: String? = null, val status: String? = null, val outgoing: Boolean = false, val person: AfPerson = AfPerson())

@Serializable
data class AfCandidatePage(val hasMore: Boolean = false, val items: List<AfCandidate> = emptyList())

@Serializable
data class AfRequestBody(val category: String)

@Serializable
data class AfError(val message: String? = null)

private class AfKind(val key: String, val label: String, val capacity: Int, val color: Color, val angle: Float)

private val AfKinds = listOf(
    AfKind("partner", "Pasangan", 1, Color(0xFFFF5C9D), 270f),
    AfKind("bestie", "Sahabat", 4, Color(0xFFA66BFF), 0f),
    AfKind("trusted", "Orang Kepercayaan", 4, Color(0xFF00D9FF), 90f),
    AfKind("sibling", "Saudara", 4, Color(0xFFFFC53D), 180f),
)
private val AfYellow = Color(0xFFFFC53D)
private val AfRed = Color(0xFFFF6B78)

private fun afLabel(key: String?) = AfKinds.firstOrNull { it.key == key }?.label ?: ""
private fun afColor(key: String?) = AfKinds.firstOrNull { it.key == key }?.color ?: BlueTheme.Cyan

private object AfApi {
    private const val BASE = "https://api.reikuroanime.my.id"
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    private suspend fun check(response: HttpResponse) {
        val code = response.status.value
        if (code in 200..299) return
        if (code == 401) throw ApiException("Sesi habis, silakan masuk lagi.", code)
        val message = try {
            response.body<AfError>().message
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        throw ApiException(message ?: ("Gagal memproses (kode " + code + ")."), code)
    }

    private suspend fun fetch(token: String, path: String): HttpResponse {
        val response = client.get(BASE + path) { header(HttpHeaders.Authorization, "Bearer " + token) }
        check(response)
        return response
    }

    suspend fun data(token: String, publicId: Int): AfData = fetch(token, "/users/" + publicId + "/affinity").body()

    suspend fun profile(token: String, publicId: Int): UpData = fetch(token, "/users/" + publicId + "/profile").body()

    suspend fun candidates(token: String, query: String, page: Int): AfCandidatePage {
        val response = client.get(BASE + "/me/affinity/candidates") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            parameter("q", query)
            parameter("page", page)
        }
        check(response)
        return response.body()
    }

    suspend fun request(token: String, publicId: Int, category: String) {
        val response = client.post(BASE + "/users/" + publicId + "/affinity") {
            header(HttpHeaders.Authorization, "Bearer " + token)
            contentType(ContentType.Application.Json)
            setBody(AfRequestBody(category))
        }
        check(response)
    }

    suspend fun accept(token: String, id: String) {
        check(client.post(BASE + "/me/affinity/" + id + "/accept") { header(HttpHeaders.Authorization, "Bearer " + token) })
    }

    suspend fun remove(token: String, id: String) {
        check(client.delete(BASE + "/me/affinity/" + id) { header(HttpHeaders.Authorization, "Bearer " + token) })
    }
}

// Disimpan di layar profil supaya data tidak hilang saat daftar digulir.
class AfHolder {
    var data by mutableStateOf<AfData?>(null)
    var error by mutableStateOf<String?>(null)
    var reload by mutableIntStateOf(0)
}

@Composable
fun AffinityTab(authGate: AuthGate, holder: AfHolder, publicId: Int, avatarUrl: String?, name: String, borderCode: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<AfItem?>(null) }
    var help by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(publicId, holder.reload) {
        holder.error = null
        try {
            holder.data = authGate.call { token -> AfApi.data(token, publicId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            holder.error = pesanGalat(e)
        }
    }

    fun act(done: String, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
                Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
                selected = null
                picking = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, (e as? ApiException)?.message ?: "Gagal. Periksa internet.", Toast.LENGTH_SHORT).show()
            }
            busy = false
            holder.reload += 1
        }
    }

    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val d = holder.data
        val failed = holder.error
        if (failed != null) {
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(failed, color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
                Text("Coba lagi", color = BlueTheme.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { holder.reload += 1 }.padding(10.dp))
            }
        }
        if (d == null) {
            if (failed == null) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BlueTheme.Cyan)
            }
            return@Column
        }

        // Permintaan masuk (hanya pemilik).
        d.incoming.forEach { item ->
            Column(Modifier.fillMaxWidth().afCard(AfYellow).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RemoteImage(url = item.person.avatarUrl, modifier = Modifier.size(42.dp).clip(CircleShape).clickable { selected = item })
                    Column(Modifier.weight(1f)) {
                        Text(item.person.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Mengajak menjadi " + afLabel(item.category), color = AfYellow, fontSize = 12.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AfButton("Tolak", BlueTheme.Panel, Modifier.weight(1f), !busy) {
                        act("Permintaan ditolak") { authGate.call { token -> AfApi.remove(token, item.id) } }
                    }
                    AfButton("Terima", BlueTheme.Electric, Modifier.weight(1f), !busy) {
                        act("Afinitas aktif") { authGate.call { token -> AfApi.accept(token, item.id) } }
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().afCard(BlueTheme.Cyan).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RkIcon("afinitas", Modifier.size(28.dp))
                Column(Modifier.weight(1f)) {
                    Text("Konstelasi Afinitas", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(d.connected.toString() + " Terhubung", color = BlueTheme.Soft, fontSize = 12.sp)
                }
                Box(Modifier.size(34.dp).clip(CircleShape).border(1.dp, BlueTheme.Cyan.copy(alpha = 0.5f), CircleShape).clickable { help = true }, contentAlignment = Alignment.Center) {
                    Text("?", color = BlueTheme.Cyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
            AfConstellation(d, avatarUrl, name, borderCode, onEmpty = { picking = it }, onPerson = { selected = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AfKinds.forEach { kind ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        AfSymbol(kind.key, kind.color, Modifier.size(16.dp))
                        Text(if (kind.key == "trusted") "Kepercayaan" else kind.label, color = kind.color, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
    }

    if (help) AfSheet(onClose = { help = false }) {
        Text("Tentang Afinitas", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text("Pasangan 1 slot. Sahabat, Orang Kepercayaan, dan Saudara masing-masing 4 slot.", color = BlueTheme.Ice, fontSize = 13.sp)
        Text("Hanya akun yang saling mengikuti yang bisa dipilih. Hubungan aktif setelah disetujui.", color = BlueTheme.Ice, fontSize = 13.sp)
        Text("Berhenti mengikuti atau memblokir akan memutus hubungan.", color = BlueTheme.Ice, fontSize = 13.sp)
    }

    picking?.let { category ->
        AfPicker(authGate, category, holder.reload, busy,
            onPick = { person -> act("Permintaan dikirim") { authGate.call { token -> AfApi.request(token, person.publicId, category) } } },
            onCancel = { id -> act("Permintaan dibatalkan") { authGate.call { token -> AfApi.remove(token, id) } } },
            onClose = { picking = null })
    }

    selected?.let { item ->
        AfPersonSheet(authGate, item, holder.data?.isMe == true, busy,
            onRemove = { act(if (item.status == "active") "Hubungan diputuskan" else "Permintaan dibatalkan") { authGate.call { token -> AfApi.remove(token, item.id) } } },
            onClose = { selected = null })
    }
}

private fun Modifier.afCard(line: Color): Modifier {
    val shape = RoundedCornerShape(20.dp)
    return clip(shape).background(BlueTheme.BgAlt.copy(alpha = 0.92f)).border(1.dp, line.copy(alpha = 0.3f), shape)
}

@Composable
private fun AfConstellation(d: AfData, avatarUrl: String?, name: String, borderCode: String?, onEmpty: (String) -> Unit, onPerson: (AfItem) -> Unit) {
    val phase: State<Float>? = if (LiteMode.on) null else rememberInfiniteTransition(label = "afinitas")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "cahaya")
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val side = if (maxWidth < 380.dp) maxWidth else 380.dp
        val slot = side * 0.13f
        val hub = side * 0.11f
        val center = side * 0.2f
        val outer = (side - slot) / 2f - 2.dp
        val inner = outer * 0.52f

        fun spot(radius: Dp, angle: Float): Pair<Dp, Dp> {
            val rad = Math.toRadians(angle.toDouble())
            return Pair(side / 2f + radius * cos(rad).toFloat(), side / 2f + radius * sin(rad).toFloat())
        }
        fun angleOf(kind: AfKind, index: Int) = if (kind.capacity == 1) kind.angle else kind.angle - 33f + 22f * index

        Box(Modifier.size(side)) {
            Canvas(Modifier.fillMaxSize()) {
                val mid = Offset(size.width / 2f, size.height / 2f)
                drawCircle(BlueTheme.Cyan.copy(alpha = 0.12f), outer.toPx(), mid, style = Stroke(1.dp.toPx()))
                drawCircle(BlueTheme.Cyan.copy(alpha = 0.12f), inner.toPx(), mid, style = Stroke(1.dp.toPx()))
                AfKinds.forEachIndexed { k, kind ->
                    val h = spot(inner, kind.angle)
                    val hubAt = Offset(h.first.toPx(), h.second.toPx())
                    val filled = d.items.count { it.category == kind.key }
                    drawLine(kind.color.copy(alpha = if (filled > 0) 0.9f else 0.35f), mid, hubAt, 1.5.dp.toPx())
                    for (i in 0 until kind.capacity) {
                        val s = spot(outer, angleOf(kind, i))
                        val at = Offset(s.first.toPx(), s.second.toPx())
                        drawLine(kind.color.copy(alpha = if (i < filled) 0.85f else 0.22f), hubAt, at, 1.2.dp.toPx())
                        val p = phase?.value
                        if (p != null && i < filled) {
                            val t = (p + k * 0.25f + i * 0.13f) % 1f
                            val light = if (t < 0.4f) mid + (hubAt - mid) * (t / 0.4f) else hubAt + (at - hubAt) * ((t - 0.4f) / 0.6f)
                            drawCircle(kind.color.copy(alpha = 0.35f), 4.dp.toPx(), light)
                            drawCircle(Color.White, 1.6.dp.toPx(), light)
                        }
                    }
                }
            }

            fun place(point: Pair<Dp, Dp>, size: Dp) = Modifier.offset(x = point.first - size / 2f, y = point.second - size / 2f).size(size)

            Box(place(Pair(side / 2f, side / 2f), center), contentAlignment = Alignment.Center) {
                if (borderCode != null) DecorAvatar(borderCode, avatarUrl, center * 0.8f, name, BlueTheme.Panel)
                else RemoteImage(url = avatarUrl, modifier = Modifier.fillMaxSize().clip(CircleShape).border(2.dp, BlueTheme.Cyan, CircleShape))
            }

            AfKinds.forEach { kind ->
                Box(place(spot(inner, kind.angle), hub).clip(CircleShape).background(BlueTheme.Bg), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().background(kind.color.copy(alpha = 0.18f)).border(1.5.dp, kind.color, CircleShape))
                    AfSymbol(kind.key, kind.color, Modifier.size(hub * 0.56f))
                }
                val mine = d.items.filter { it.category == kind.key }
                for (i in 0 until kind.capacity) {
                    val item = mine.getOrNull(i)
                    val point = spot(outer, angleOf(kind, i))
                    if (item == null) {
                        val open = if (d.isMe) Modifier.clickable { onEmpty(kind.key) } else Modifier
                        Box(place(point, slot).clip(CircleShape).background(BlueTheme.Bg).border(1.dp, kind.color.copy(alpha = 0.4f), CircleShape).then(open), contentAlignment = Alignment.Center) {
                            if (d.isMe) Canvas(Modifier.size(slot * 0.36f)) {
                                val c = kind.color.copy(alpha = 0.8f)
                                drawLine(c, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.8.dp.toPx(), StrokeCap.Round)
                                drawLine(c, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.8.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    } else {
                        val waiting = item.status != "active"
                        val ring = if (waiting) AfYellow else kind.color
                        Box(place(point, slot).clickable { onPerson(item) }) {
                            Box(Modifier.fillMaxSize().clip(CircleShape).background(ring.copy(alpha = 0.3f)).padding(2.dp)) {
                                RemoteImage(url = item.person.avatarUrl, modifier = Modifier.fillMaxSize().clip(CircleShape))
                            }
                            Box(Modifier.fillMaxSize().border(2.dp, ring, CircleShape))
                            if (waiting) Canvas(Modifier.align(Alignment.BottomEnd).size(slot * 0.34f)) {
                                val r = size.width / 2f
                                drawCircle(AfYellow, r)
                                drawLine(BlueTheme.Bg, Offset(r, r * 0.45f), Offset(r, r), 1.4.dp.toPx(), StrokeCap.Round)
                                drawLine(BlueTheme.Bg, Offset(r, r), Offset(r * 1.45f, r), 1.4.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Simbol kategori, digambar di kanvas 24 x 24.
@Composable
private fun AfSymbol(key: String, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 24f
        val pen = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path()
        when (key) {
            "partner" -> {
                p.moveTo(12f * u, 21f * u)
                p.cubicTo(1f * u, 14f * u, 1f * u, 4f * u, 7.5f * u, 4f * u)
                p.cubicTo(10f * u, 4f * u, 11.5f * u, 5.5f * u, 12f * u, 8f * u)
                p.cubicTo(12.5f * u, 5.5f * u, 14f * u, 4f * u, 16.5f * u, 4f * u)
                p.cubicTo(23f * u, 4f * u, 23f * u, 14f * u, 12f * u, 21f * u)
                p.close()
                drawPath(p, color)
            }
            "bestie" -> {
                drawCircle(color, 3.4f * u, Offset(8f * u, 8f * u), style = pen)
                drawCircle(color, 3.4f * u, Offset(16f * u, 8f * u), style = pen)
                drawArc(color, 180f, 180f, false, Offset(2f * u, 14f * u), Size(12f * u, 12f * u), style = pen)
                drawArc(color, 180f, 180f, false, Offset(10f * u, 14f * u), Size(12f * u, 12f * u), style = pen)
            }
            "trusted" -> {
                p.moveTo(12f * u, 2f * u)
                p.lineTo(20f * u, 5f * u)
                p.lineTo(19f * u, 15f * u)
                p.lineTo(12f * u, 22f * u)
                p.lineTo(5f * u, 15f * u)
                p.lineTo(4f * u, 5f * u)
                p.close()
                p.moveTo(8.5f * u, 12f * u)
                p.lineTo(11f * u, 14.5f * u)
                p.lineTo(16f * u, 9f * u)
                drawPath(p, color, style = pen)
            }
            else -> {
                drawCircle(color, 6.5f * u, Offset(9f * u, 12f * u), style = pen)
                drawCircle(color, 6.5f * u, Offset(15f * u, 12f * u), style = pen)
            }
        }
    }
}

@Composable
private fun AfSheet(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HideWhilePlaying()
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = Jakarta)) {
            Box(
                Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
                contentAlignment = Alignment.BottomCenter
            ) {
                val shown = remember { MutableTransitionState(LiteMode.on).apply { targetState = true } }
                AnimatedVisibility(visibleState = shown, enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn()) {
                    val shape = RoundedCornerShape(24.dp)
                    Column(
                        Modifier.padding(10.dp).fillMaxWidth().clip(shape).background(BlueTheme.BgAlt)
                            .border(1.dp, BlueTheme.Cyan.copy(alpha = 0.3f), shape)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
private fun AfButton(text: String, color: Color, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.height(44.dp).clip(CircleShape).background(color.copy(alpha = if (enabled) 1f else 0.5f)).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// Daftar akun saling mengikuti untuk mengisi slot kosong.
@Composable
private fun AfPicker(authGate: AuthGate, category: String, reload: Int, busy: Boolean, onPick: (AfPerson) -> Unit, onCancel: (String) -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<AfCandidate>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var more by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, reload, retry) {
        loading = true
        error = null
        if (query.isNotEmpty()) delay(350)
        try {
            val result = authGate.call { token -> AfApi.candidates(token, query.trim(), 1) }
            items = result.items
            more = result.hasMore
            page = 1
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
        loading = false
    }

    AfSheet(onClose) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AfSymbol(category, afColor(category), Modifier.size(22.dp))
            Text("Pilih " + afLabel(category), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("Tutup", color = BlueTheme.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose).padding(6.dp))
        }
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(BlueTheme.Bg).padding(12.dp)) {
            if (query.isEmpty()) Text("Cari nama atau ID", color = BlueTheme.Soft, fontSize = 14.sp)
            BasicTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = Jakarta),
                cursorBrush = SolidColor(BlueTheme.Cyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
        val failed = error
        if (loading) Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BlueTheme.Cyan)
        } else if (failed != null) {
            Text(failed, color = Color.White, fontSize = 13.sp)
            Text("Coba lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { retry += 1 }.padding(8.dp))
        } else if (items.isEmpty()) {
            Text(if (query.isEmpty()) "Belum ada akun yang saling mengikuti dengan Anda." else "Tidak ditemukan.", color = BlueTheme.Soft, fontSize = 13.sp)
        } else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.person.publicId }) { c ->
                Row(Modifier.fillMaxWidth().afCard(if (c.status == "pending") AfYellow else BlueTheme.Cyan).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    RemoteImage(url = c.person.avatarUrl, modifier = Modifier.size(44.dp).clip(CircleShape))
                    Column(Modifier.weight(1f)) {
                        Text(c.person.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val note = when {
                            c.status == "active" -> "Sudah " + afLabel(c.category)
                            c.status == "pending" && c.outgoing -> "Menunggu Konfirmasi"
                            c.status == "pending" -> "Mengirim permintaan kepada Anda"
                            else -> "ID " + c.person.publicId
                        }
                        Text(note, color = if (c.status == "pending") AfYellow else BlueTheme.Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val id = c.affinityId
                    if (c.status == null) AfButton("Pilih", BlueTheme.Electric, Modifier.width(76.dp), !busy) { onPick(c.person) }
                    else if (c.status == "pending" && c.outgoing && id != null) AfButton("Batalkan", Color(0xFFB3404A), Modifier.width(90.dp), !busy) { onCancel(id) }
                }
            }
            if (more) item {
                Text("Muat lagi", color = BlueTheme.Cyan, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                    val next = page + 1
                    val asked = query.trim()
                    more = false
                    scope.launch {
                        try {
                            val result = authGate.call { token -> AfApi.candidates(token, asked, next) }
                            if (asked == query.trim()) {
                                items = (items + result.items).distinctBy { it.person.publicId }
                                page = next
                                more = result.hasMore
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            more = true
                        }
                    }
                }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun AfPersonSheet(authGate: AuthGate, item: AfItem, owner: Boolean, busy: Boolean, onRemove: () -> Unit, onClose: () -> Unit) {
    val person = item.person
    var profile by remember { mutableStateOf<UpData?>(null) }
    var full by remember { mutableStateOf(false) }
    var chat by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(person.publicId) {
        try {
            profile = authGate.call { token -> AfApi.profile(token, person.publicId) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tombol pesan tetap tersembunyi kalau profil gagal dimuat.
        }
    }
    if (full) {
        UserProfileDialog(authGate, person.publicId, onClose = { full = false })
        return
    }
    AfSheet(onClose) {
        Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val ring = person.borderCode
            if (ring != null) DecorAvatar(ring, person.avatarUrl, 70.dp, person.displayName, BlueTheme.Panel)
            else RemoteImage(url = person.avatarUrl, modifier = Modifier.size(84.dp).clip(CircleShape).border(2.dp, afColor(item.category), CircleShape))
            NameText(person.nameEffect, person.displayName, 20.sp)
            Text("ID " + person.publicId, color = BlueTheme.Soft, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LevelPlate(person.level)
                if (person.developer) DeveloperPlate(small = true)
                else person.titleName?.let { TitlePlate(it) }
            }
            if (person.premium) Text("PREMIUM", color = BlueTheme.Gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AfSymbol(item.category, afColor(item.category), Modifier.size(16.dp))
                Text(afLabel(item.category), color = afColor(item.category), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            val status = when {
                item.status == "active" -> "Terhubung"
                item.outgoing -> "Menunggu Konfirmasi"
                else -> "Permintaan masuk"
            }
            Text(status, color = if (item.status == "active") Color(0xFF3DE06A) else AfYellow, fontSize = 13.sp)
            AfButton("Lihat Detail Profil", BlueTheme.Panel, Modifier.fillMaxWidth()) { full = true }
            val other = profile
            if (other != null && !other.isMe && !other.isBlocked) AfButton("Kirim Pesan", BlueTheme.Electric, Modifier.fillMaxWidth()) { chat = true }
            // Tombol pengelolaan hanya di profil sendiri; permintaan masuk punya tombol di daftar.
            if (owner && (item.status == "active" || item.outgoing)) {
                if (item.status != "active") AfButton("Batalkan Permintaan", Color(0xFFB3404A), Modifier.fillMaxWidth(), !busy, onRemove)
                else if (!confirm) Text("Putuskan Hubungan Afinitas", color = AfRed, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { confirm = true }.padding(10.dp))
                else {
                    Text("Putuskan hubungan dengan " + person.displayName + "?", color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AfButton("Batal", BlueTheme.Panel, Modifier.weight(1f)) { confirm = false }
                        AfButton("Putuskan", Color(0xFFB3404A), Modifier.weight(1f), !busy, onRemove)
                    }
                }
            }
        }
    }
    if (chat) ChatDialog(authGate, person.publicId, person.displayName, onClose = { chat = false })
}
