package id.my.reikuroanime.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import java.util.Locale

private val Navy = Color(0xFF050B16)
private val Card = Color(0xFF0A2E63)
private val Ice = Color(0xFFB9E5FF)
private val Dim = Color(0xFF9AAAC0)
private val Cyan = Color(0xFF00D9FF)

internal object NewAnime {
    var open by mutableStateOf(false)
        private set

    // Data terakhir disimpan di memori supaya halaman langsung tampil saat kembali.
    var last: List<AnimeSummary>? = null

    // Animasi hanya diputar sekali per kunjungan, tidak diulang saat digulir atau kembali dari detail.
    var entered = false
    val seen = HashSet<String>()

    fun show() {
        entered = false
        seen.clear()
        open = true
    }

    fun close() {
        open = false
    }
}

@Composable
internal fun NewAnimeScreen(gridState: LazyGridState, onOpen: (String) -> Unit) {
    var list by remember { mutableStateOf(NewAnime.last) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val enter = remember { Animatable(if (LiteMode.on || NewAnime.entered) 1f else 0f) }

    LaunchedEffect(Unit) {
        NewAnime.entered = true
        if (enter.value < 1f) enter.animateTo(1f, tween(240))
    }
    LaunchedEffect(attempt) {
        failed = false
        try {
            val items = AnimeApi.getAnimeList(limit = 30, sort = "released").items.distinctBy { it.id }
            NewAnime.last = items
            list = items
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }
    BackHandler { NewAnime.close() }

    Column(
        Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = enter.value
                translationX = (1f - enter.value) * 32.dp.toPx()
            }
            .background(Navy)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(44.dp).clickable { NewAnime.close() }, contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(20.dp)) {
                    val w = size.width
                    val s = 2.2.dp.toPx()
                    drawLine(Ice, Offset(w, w / 2), Offset(0f, w / 2), s, StrokeCap.Round)
                    drawLine(Ice, Offset(0f, w / 2), Offset(w * 0.45f, w * 0.1f), s, StrokeCap.Round)
                    drawLine(Ice, Offset(0f, w / 2), Offset(w * 0.45f, w * 0.9f), s, StrokeCap.Round)
                }
            }
            Text("Anime Baru", color = Ice, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        val data = list
        when {
            data == null && failed -> Notice("Gagal memuat. Ketuk untuk coba lagi.") { attempt++ }
            data == null -> Loading()
            data.isEmpty() -> Notice("Belum ada anime.") { attempt++ }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp, end = 12.dp, top = 8.dp,
                    bottom = 24.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(data.take(30), key = { _, anime -> anime.id }) { index, anime ->
                    NewCard(anime, index, onOpen)
                }
            }
        }
    }
}

@Composable
private fun NewCard(anime: AnimeSummary, index: Int, onOpen: (String) -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && !LiteMode.on) 0.96f else 1f, label = "tekan")
    val shown = remember { Animatable(if (LiteMode.on || anime.id in NewAnime.seen) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (shown.value < 1f) shown.animateTo(1f, tween(240, delayMillis = (index % 3) * 60))
        NewAnime.seen.add(anime.id)
    }
    Column(
        Modifier
            .graphicsLayer {
                alpha = shown.value
                val s = (0.94f + 0.06f * shown.value) * scale
                scaleX = s
                scaleY = s
            }
            .clickable(interactionSource = source, indication = null) { onOpen(anime.slug) }
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp))
                .background(Card).border(1.dp, Cyan.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = anime.posterUrl,
                contentDescription = anime.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
            if (anime.isNew) NewBadge(Modifier.align(Alignment.TopStart))
            anime.rating?.let { CornerRating(it, Modifier.align(Alignment.TopEnd)) }
        }
        Text(
            anime.title, color = Ice, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
            minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun NewBadge(modifier: Modifier) {
    var glow: State<Float>? = null
    if (!LiteMode.on) {
        glow = rememberInfiniteTransition(label = "baru").animateFloat(
            0f, 0.3f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "kilau"
        )
    }
    Box(
        modifier.padding(5.dp).clip(RoundedCornerShape(50)).background(Cyan.copy(alpha = 0.85f))
            .drawWithContent {
                drawContent()
                drawRect(Color.White.copy(alpha = glow?.value ?: 0f))
            }
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text("BARU", color = Navy, fontSize = 9.sp, fontWeight = FontWeight.Black)
    }
}

// Menempel di sudut kanan atas: hanya sudut kanan atas dan kiri bawah yang membulat.
@Composable
private fun CornerRating(rating: Double, modifier: Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(topEnd = 12.dp, bottomStart = 12.dp))
            .background(Color(0xD9070B14)).padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(10.dp)) {
            val c = size.width / 2f
            val p = Path()
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) c else c * 0.45f
                val a = -Math.PI / 2 + i * Math.PI / 5
                val x = c + r * kotlin.math.cos(a).toFloat()
                val y = c + r * kotlin.math.sin(a).toFloat()
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, Color(0xFFFACC15))
        }
        Spacer(Modifier.width(3.dp))
        Text(String.format(Locale.US, "%.2f", rating), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Notice(text: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = Dim, fontSize = 14.sp)
    }
}

@Composable
private fun Loading() {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        Modifier.weight(1f).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp))
                            .background(Card.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}
