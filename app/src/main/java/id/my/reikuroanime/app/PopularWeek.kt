package id.my.reikuroanime.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
data class WeekAnime(
    val rank: Int,
    val id: String,
    val title: String,
    val slug: String,
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val synopsis: String? = null,
    val rating: Double? = null,
    val totalEpisodes: Int? = null,
    val latestEpisode: Int? = null,
    val totalViews: Long = 0,
    val ongoing: Boolean = false,
) {
    val episodeCount: Int?
        get() = if (ongoing) latestEpisode else totalEpisodes ?: latestEpisode
}

@Serializable
private data class WeekResponse(val items: List<WeekAnime> = emptyList())

internal object PopularWeekApi {
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    }

    // Data terakhir disimpan di memori supaya halaman langsung tampil saat dibuka lagi.
    var last: List<WeekAnime>? = null
        private set

    suspend fun get(): List<WeekAnime> {
        val response = client.get("https://api.reikuroanime.my.id/popular/week")
        if (response.status.value !in 200..299) throw Exception("Gagal memuat Populer Minggu Ini.")
        return response.body<WeekResponse>().items.also { last = it }
    }
}

internal object PopularWeek {
    var open by mutableStateOf(false)
}

private val Card = Color(0xFF0A2E63)
private val Ice = Color(0xFFB9E5FF)
private val Dim = Color(0xFF9AAAC0)
private val Navy = Color(0xFF050B16)
private val Cyan = Color(0xFF00D9FF)

@Composable
internal fun PopularWeekScreen(listState: LazyListState, onBack: () -> Unit, onOpen: (String) -> Unit) {
    var list by remember { mutableStateOf(PopularWeekApi.last) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        try {
            list = PopularWeekApi.get()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().background(Navy)
            .pointerInput(Unit) { detectTapGestures { } }.statusBarsPadding()
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(20.dp)) {
                    val w = size.width
                    val s = 2.2.dp.toPx()
                    drawLine(Ice, Offset(w, w / 2), Offset(0f, w / 2), s, StrokeCap.Round)
                    drawLine(Ice, Offset(0f, w / 2), Offset(w * 0.45f, w * 0.1f), s, StrokeCap.Round)
                    drawLine(Ice, Offset(0f, w / 2), Offset(w * 0.45f, w * 0.9f), s, StrokeCap.Round)
                }
            }
            Text("Populer Minggu Ini", color = Ice, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val data = list
        when {
            data == null && failed -> Message("Gagal memuat. Ketuk untuk coba lagi.") { attempt++ }
            data == null -> Skeleton()
            data.isEmpty() -> Message("Belum ada anime.") { attempt++ }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "first") { PosterCard(data[0], Modifier.fillMaxWidth(), 16f / 10f, true, onOpen) }
                if (data.size > 1) item(key = "pair") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        data.subList(1, minOf(3, data.size)).forEach {
                            PosterCard(it, Modifier.weight(1f), 2f / 3f, false, onOpen)
                        }
                        if (data.size == 2) Spacer(Modifier.weight(1f))
                    }
                }
                items(data.drop(3), key = { it.id }) { ListCard(it, onOpen) }
            }
        }
    }
}

@Composable
private fun Message(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = Dim, fontSize = 14.sp)
    }
}

@Composable
private fun Skeleton() {
    @Composable
    fun Block(modifier: Modifier) = Box(modifier.clip(RoundedCornerShape(14.dp)).background(Card.copy(alpha = 0.45f)))
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Block(Modifier.fillMaxWidth().aspectRatio(16f / 10f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) { Block(Modifier.weight(1f).aspectRatio(2f / 3f)) }
        }
        Block(Modifier.fillMaxWidth().height(150.dp))
    }
}

// Muncul bertahap (10 pertama) dan mengecil sedikit saat ditekan. Mode Lite: tanpa animasi.
@Composable
private fun Modifier.weekCard(rank: Int, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !LiteMode.on) 0.97f else 1f, label = "tekan")
    val shown = remember { Animatable(if (LiteMode.on || rank > 10) 1f else 0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(260, delayMillis = if (rank > 10) 0 else rank * 45)) }
    return this.graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 24.dp.toPx()
        scaleX = scale
        scaleY = scale
    }.clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
private fun RankBadge(rank: Int, big: Boolean, modifier: Modifier) {
    val color = when (rank) {
        1 -> Color(0xFFFACC15)
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFE29A4F)
        else -> Cyan
    }
    var glow = 0f
    if (rank <= 3 && !LiteMode.on) {
        val t by rememberInfiniteTransition(label = "label").animateFloat(
            0f, 0.35f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "kilau"
        )
        glow = t
    }
    Box(
        modifier.clip(RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp)).background(color)
            .drawWithContent {
                drawContent()
                drawRect(Color.White.copy(alpha = glow))
            }
            .padding(horizontal = if (big) 18.dp else 10.dp, vertical = if (big) 8.dp else 4.dp)
    ) {
        Text("#" + rank, color = Navy, fontSize = if (big) 20.sp else 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun Poster(anime: WeekAnime, modifier: Modifier, big: Boolean) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(Card)) {
        // Bagian atas gambar dipertahankan supaya wajah karakter tidak terpotong.
        AsyncImage(
            model = if (big) anime.bannerUrl ?: anime.posterUrl else anime.posterUrl,
            contentDescription = anime.title,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        PosterScrim()
        RankBadge(anime.rank, big, Modifier.align(Alignment.TopStart))
        anime.episodeCount?.let {
            Text("Eps " + it, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
    }
}

@Composable
private fun PosterCard(anime: WeekAnime, modifier: Modifier, ratio: Float, big: Boolean, onOpen: (String) -> Unit) {
    Column(modifier.weekCard(anime.rank) { onOpen(anime.slug) }) {
        Box {
            Poster(anime, Modifier.fillMaxWidth().aspectRatio(ratio), big)
            anime.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd)) }
        }
        Text(anime.title, color = Ice, fontSize = if (big) 17.sp else 14.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        Views(anime.totalViews)
    }
}

@Composable
private fun ListCard(anime: WeekAnime, onOpen: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().weekCard(anime.rank) { onOpen(anime.slug) }
            .clip(RoundedCornerShape(16.dp)).background(Card.copy(alpha = 0.4f))
            .border(1.dp, Cyan.copy(alpha = 0.15f), RoundedCornerShape(16.dp)).padding(8.dp)
    ) {
        Poster(anime, Modifier.width(104.dp).aspectRatio(2f / 3f), false)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(anime.title, color = Ice, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                anime.rating?.let { RatingBadge(it) }
                Views(anime.totalViews)
            }
            val text = anime.synopsis?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (text.isNotEmpty()) {
                Text(text, color = Dim, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Views(count: Long) {
    val text = when {
        count >= 1_000_000L -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(13.dp)) {
            val w = size.width
            drawOval(Dim, Offset(0f, w * 0.2f), Size(w, w * 0.6f), style = Stroke(w * 0.1f))
            drawCircle(Dim, w * 0.15f, Offset(w / 2, w / 2))
        }
        Text(" " + text + " views", color = Dim, fontSize = 11.sp, maxLines = 1)
    }
}
