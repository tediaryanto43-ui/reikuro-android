package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val DetailBg = Color(0xFF050B16)
private val CardBg = Color(0xFF0A2E63)
private val ChipBg = Color(0xFF163A5F)
private val SoftText = Color(0xFF9AAAC0)
private val GoldBorder = Color(0x9900D9FF)
private val DarkInk = Color(0xFF000000)
private val LockGray = Color(0xFF64748B)

private val DAY_NAMES = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
private val ISO_PATTERNS = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")

private sealed interface DetailState {
    data object Loading : DetailState
    data class Success(val detail: AnimeDetail, val episodes: List<Episode>) : DetailState
    data class Failure(val message: String) : DetailState
}

// Unknown = status belum diketahui (memuat atau gagal dimuat): tanpa tanda.
private enum class EpisodeState { Unknown, Locked, Open }

private fun episodeStateOf(
    id: String,
    access: AccessResponse?,
    unlocked: Set<String>?
): EpisodeState {
    if (access == null) return EpisodeState.Unknown
    if (access.premiumActive) return EpisodeState.Open
    if (unlocked == null) return EpisodeState.Unknown
    return if (id in unlocked) EpisodeState.Open else EpisodeState.Locked
}

private fun parseIso(text: String): Long? {
    for (pattern in ISO_PATTERNS) {
        try {
            val format = SimpleDateFormat(pattern, Locale.US)
            format.timeZone = TimeZone.getTimeZone("UTC")
            val date = format.parse(text)
            if (date != null) return date.time
        } catch (e: Exception) {
            // Coba pola berikutnya.
        }
    }
    return null
}

private fun formatDate(millis: Long): String {
    val format = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID"))
    format.timeZone = TimeZone.getTimeZone("Asia/Jakarta")
    return format.format(Date(millis))
}

// Teks relatif kalau kurang dari 30 hari; selain itu null (pakai tanggal biasa).
private fun timeAgo(millis: Long, now: Long): String? {
    val diff = now - millis
    if (diff < 0) return null
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        hours < 24 -> "$hours jam lalu"
        days < 30 -> "$days hari lalu"
        else -> null
    }
}

private fun episodeDate(text: String, now: Long): String {
    val millis = parseIso(text) ?: return ""
    return timeAgo(millis, now) ?: formatDate(millis)
}

private fun dayName(day: Int): String = DAY_NAMES.getOrNull(day - 1) ?: ""

private fun scheduleText(items: List<ScheduleItem>): String {
    val sorted = items.sortedBy { it.dayOfWeek }
    val times = sorted.map { it.airTime }.distinct()
    return if (times.size == 1) {
        "Update Setiap " + sorted.joinToString(" & ") { dayName(it.dayOfWeek) } +
            " Jam " + times[0] + " WIB"
    } else {
        "Update " + sorted.joinToString(", ") { dayName(it.dayOfWeek) + " " + it.airTime } + " WIB"
    }
}

private fun statusLabel(status: String): String = when (status) {
    "ongoing" -> "Berlangsung"
    "completed" -> "Selesai"
    "upcoming" -> "Segera tayang"
    else -> status
}

private fun fmtCount(n: Long): String {
    val text = when {
        n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000 -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
    return text.replace(".0", "")
}

@Composable
fun AnimeDetailScreen(slug: String, authGate: AuthGate, onBack: () -> Unit, onWatch: (String) -> Unit) {
    BackHandler(onBack = onBack)
    var reloadKey by remember { mutableIntStateOf(0) }
    var state by remember(slug) { mutableStateOf<DetailState>(DetailState.Loading) }

    LaunchedEffect(slug, reloadKey) {
        state = DetailState.Loading
        state = try {
            val detail = AnimeApi.getAnime(slug)
            val episodes = AnimeApi.getEpisodes(slug)
            DetailState.Success(detail, episodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            DetailState.Failure(pesanGalat(e))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailBg)
    ) {
        when (val s = state) {
            is DetailState.Loading -> {
                Text(
                    text = "Memuat...",
                    color = SoftText,
                    modifier = Modifier.align(Alignment.Center)
                )
                TopBar(
                    title = null,
                    solid = false,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
            is DetailState.Failure -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = s.message, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(16.dp))
                    RetryButton(onClick = { reloadKey++ })
                }
                TopBar(
                    title = null,
                    solid = false,
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopStart)
                )
            }
            is DetailState.Success -> DetailContent(s.detail, s.episodes, authGate, onBack, onWatch)
        }
    }
}

@Composable
private fun DetailContent(
    detail: AnimeDetail,
    episodes: List<Episode>,
    authGate: AuthGate,
    onBack: () -> Unit,
    onWatch: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val now = remember { System.currentTimeMillis() }
    var ascending by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }
    var overflow by remember { mutableStateOf(false) }

    // null = status belum diketahui (memuat atau gagal dimuat).
    var subscribed by remember(detail.id) { mutableStateOf<Boolean?>(null) }
    var count by remember(detail.id) { mutableIntStateOf(detail.bookmarkCount) }
    var busy by remember(detail.id) { mutableStateOf(false) }
    var statusKey by remember(detail.id) { mutableIntStateOf(0) }

    // Saldo token dan status premium; episode yang sudah dibuka. null = belum diketahui.
    var access by remember(detail.id) { mutableStateOf<AccessResponse?>(null) }
    var unlocked by remember(detail.id) { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(detail.id, statusKey) {
        subscribed = try {
            authGate.call { token -> AnimeApi.getBookmark(detail.id, token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (statusKey > 0) {
                Toast.makeText(context, "Status subscribe belum bisa dimuat.", Toast.LENGTH_SHORT).show()
            }
            null
        }
    }

    LaunchedEffect(detail.id) {
        try {
            access = authGate.call { token -> AnimeApi.getAccess(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tanpa tanda kunci dan tanpa penghitung kalau gagal dimuat.
        }
    }

    LaunchedEffect(detail.id) {
        try {
            unlocked = authGate.call { token -> AnimeApi.getUnlocks(detail.slug, token) }.toSet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Tanpa tanda kunci kalau gagal dimuat.
        }
    }

    val listState = rememberLazyListState()
    val thresholdPx = with(LocalDensity.current) { 200.dp.toPx() }
    val solid by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx
        }
    }

    val sorted = remember(episodes, ascending) {
        if (ascending) episodes.sortedBy { it.number } else episodes.sortedByDescending { it.number }
    }
    val totalViews = remember(episodes) { episodes.sumOf { it.viewCount } }
    val latest = remember(episodes) { episodes.mapNotNull { parseIso(it.publishedAt) }.maxOrNull() }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imageUrl = detail.bannerUrl ?: detail.posterUrl
    val scheduleLine = if (detail.schedule.isNotEmpty()) scheduleText(detail.schedule) else null
    val recentLine = latest?.let { t ->
        val ago = timeAgo(t, now)
        if (ago != null) "Baru tayang $ago" else "Terakhir tayang " + formatDate(t)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = navBottom + 96.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF0A2A52), Color(0xFF0A2E63))
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x99000000), Color.Transparent, Color.Transparent, DetailBg)
                                )
                            )
                    )
                }
            }

            if (scheduleLine != null || recentLine != null) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                        ScheduleCard(
                            line1 = scheduleLine ?: recentLine ?: "",
                            line2 = if (scheduleLine != null) recentLine else null
                        )
                    }
                }
            }

            item {
                Text(
                    text = detail.title,
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 14.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rate = detail.rating
                    if (rate != null) RatingChip(rate)
                    val studioName = detail.studio
                    if (!studioName.isNullOrBlank()) InfoChip(studioName)
                    val year = detail.releaseYear
                    if (year != null) InfoChip(year.toString())
                    val typeName = detail.type
                    if (!typeName.isNullOrBlank()) InfoChip(typeName)
                    InfoChip(statusLabel(detail.status), tone = when (detail.status.lowercase()) {
                        "ongoing" -> BlueTheme.Cyan
                        "completed" -> BlueTheme.Success
                        else -> SoftText
                    })
                    if (totalViews > 0) InfoChip(fmtCount(totalViews) + " tonton")
                }
            }

            if (detail.genres.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 20.dp, end = 20.dp, top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (genre in detail.genres) {
                            InfoChip(genre.name, outlined = true)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 22.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    WatchButton(
                        onClick = {
                            val first = episodes.minByOrNull { it.number }
                            if (first != null) {
                                onWatch(first.id)
                            } else {
                                Toast.makeText(context, "Belum ada episode", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.weight(1.1f)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SubscribeButton(
                            subscribed = subscribed,
                            busy = busy,
                            onClick = {
                                val current = subscribed
                                if (busy) {
                                    // Sedang memproses: abaikan ketukan.
                                } else if (current == null) {
                                    statusKey++
                                } else {
                                    busy = true
                                    scope.launch {
                                        try {
                                            val result = authGate.call { token ->
                                                AnimeApi.setBookmark(detail.id, token, !current)
                                            }
                                            if (result != current) {
                                                count = (count + (if (result) 1 else -1)).coerceAtLeast(0)
                                            }
                                            subscribed = result
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            Toast.makeText(
                                                context,
                                                pesanGalat(e),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        } finally {
                                            busy = false
                                        }
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = fmtCount(count.toLong()) + (if (count == 1) " subscriber" else " subscribers"),
                            color = SoftText,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp)) {
                    Text(
                        text = "Sinopsis",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val synopsis = detail.synopsis
                    if (synopsis.isNullOrBlank()) {
                        Text(text = "Sinopsis belum tersedia.", color = SoftText, fontSize = 16.sp)
                    } else {
                        Text(
                            text = synopsis,
                            color = SoftText,
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            maxLines = if (expanded) Int.MAX_VALUE else 5,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (!expanded) overflow = result.hasVisualOverflow
                            }
                        )
                        if (overflow || expanded) {
                            Text(
                                text = if (expanded) "Tutup" else "Selengkapnya",
                                color = BlueTheme.Cyan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .clickable { expanded = !expanded }
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Episodes (" + episodes.size + ")",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    SortPill(ascending = ascending, onClick = { ascending = !ascending })
                }
            }

            if (sorted.isEmpty()) {
                item {
                    Text(
                        text = "Belum ada episode.",
                        color = SoftText,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            } else {
                items(sorted, key = { it.id }) { episode ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp)) {
                        EpisodeCard(
                            episode = episode,
                            now = now,
                            state = episodeStateOf(episode.id, access, unlocked),
                            onClick = { onWatch(episode.id) }
                        )
                    }
                }
            }
        }

        val loadedAccess = access
        if (loadedAccess != null) {
            TokenCounter(
                access = loadedAccess,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = navBottom + 16.dp)
            )
        }

        TopBar(
            title = detail.title,
            solid = solid,
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopStart)
        )
    }
}

// Bar atas: transparan di atas banner, solid dengan judul setelah digulir.
@Composable
private fun TopBar(title: String?, solid: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(
        targetValue = if (solid) DetailBg else Color.Transparent,
        label = "topBg"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (solid && title != null) 1f else 0f,
        label = "topTitle"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bg)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BackButton(onBack = onBack)
        Spacer(modifier = Modifier.width(12.dp))
        if (title != null) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { alpha = titleAlpha }
            )
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0x66000000))
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.5.dp.toPx()
            drawLine(Color.White, Offset(w, h / 2f), Offset(0f, h / 2f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(0f, h / 2f), Offset(w * 0.5f, 0f), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(0f, h / 2f), Offset(w * 0.5f, h), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun ScheduleCard(line1: String, line2: String?) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0A2A52))
            .border(1.dp, GoldBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0B3A78)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val sw = 2.dp.toPx()
                drawRoundRect(
                    color = BlueTheme.Cyan,
                    topLeft = Offset(sw / 2f, sw * 1.5f),
                    size = Size(size.width - sw, size.height - sw * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = sw)
                )
                drawLine(
                    BlueTheme.Cyan,
                    Offset(sw / 2f, size.height * 0.38f),
                    Offset(size.width - sw / 2f, size.height * 0.38f),
                    strokeWidth = sw
                )
                drawLine(
                    BlueTheme.Cyan,
                    Offset(size.width * 0.3f, 0f),
                    Offset(size.width * 0.3f, sw * 2.5f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    BlueTheme.Cyan,
                    Offset(size.width * 0.7f, 0f),
                    Offset(size.width * 0.7f, sw * 2.5f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = line1,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            if (line2 != null) {
                Text(text = line2, color = BlueTheme.Cyan, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun DetailStar(color: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val cx = size.width / 2f
        val cy = size.height * 0.53f
        val r = size.width / 2f
        val p = androidx.compose.ui.graphics.Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
            val x = cx + (rad * Math.cos(ang)).toFloat()
            val y = cy + (rad * Math.sin(ang)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, color)
    }
}

@Composable
private fun RatingChip(rating: Double) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(ChipBg)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DetailStar(BlueTheme.Gold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = String.format(java.util.Locale.US, "%.1f", rating),
            color = androidx.compose.ui.graphics.Color.White,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun InfoChip(text: String, outlined: Boolean = false, tone: Color? = null) {
    val shape = RoundedCornerShape(percent = 50)
    val base = Modifier.clip(shape)
    val styled = if (outlined) {
        base.border(1.dp, GoldBorder, shape)
    } else {
        base.background(ChipBg)
    }
    Box(modifier = styled.padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(
            text = text,
            color = tone ?: if (outlined) BlueTheme.Cyan else Color(0xFFB9E5FF),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun WatchButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(BlueTheme.Cyan)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            drawCircle(DarkInk)
            val triangle = Path().apply {
                moveTo(size.width * 0.42f, size.height * 0.3f)
                lineTo(size.width * 0.42f, size.height * 0.7f)
                lineTo(size.width * 0.72f, size.height * 0.5f)
                close()
            }
            drawPath(triangle, BlueTheme.Cyan)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Mulai Tonton",
            color = DarkInk,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SubscribeButton(
    subscribed: Boolean?,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOn = subscribed == true
    val shape = RoundedCornerShape(27.dp)
    val tint = if (isOn) BlueTheme.Cyan else Color.White
    val surface = if (isOn) {
        Modifier
            .background(Color(0xFF0A2A52))
            .border(1.dp, GoldBorder, shape)
    } else {
        Modifier.background(Color(0xCC0A2E63)).border(1.dp, ChipBg, shape)
    }
    Row(
        modifier = modifier
            .graphicsLayer { alpha = if (busy || subscribed == null) 0.6f else 1f }
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .then(surface)
            .clickable(enabled = !busy, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BellIcon(filled = isOn, color = tint)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isOn) "Unsubscribe" else "Subscribe",
            color = tint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun BellIcon(filled: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.78f)
            cubicTo(w * 0.26f, h * 0.70f, w * 0.28f, h * 0.55f, w * 0.28f, h * 0.45f)
            cubicTo(w * 0.28f, h * 0.28f, w * 0.38f, h * 0.18f, w * 0.5f, h * 0.18f)
            cubicTo(w * 0.62f, h * 0.18f, w * 0.72f, h * 0.28f, w * 0.72f, h * 0.45f)
            cubicTo(w * 0.72f, h * 0.55f, w * 0.74f, h * 0.70f, w * 0.86f, h * 0.78f)
            close()
        }
        if (filled) {
            drawPath(body, color)
        } else {
            drawPath(
                body,
                color,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        drawLine(color, Offset(w * 0.5f, h * 0.06f), Offset(w * 0.5f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(color, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.9f))
    }
}

@Composable
private fun SortPill(ascending: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(ChipBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (ascending) "Urut: 1 - 99" else "Urut: 99 - 1",
            color = Color.White,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.width(8.dp))
        SmallChevron(up = ascending, color = BlueTheme.Cyan)
    }
}

@Composable
private fun SmallChevron(up: Boolean, color: Color) {
    Canvas(modifier = Modifier.size(width = 12.dp, height = 7.dp)) {
        val path = Path().apply {
            if (up) {
                moveTo(0f, size.height)
                lineTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
            } else {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
            }
        }
        drawPath(
            path,
            color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun LockIcon(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.dp.toPx()
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.27f, h * 0.06f),
            size = Size(w * 0.46f, h * 0.5f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawLine(color, Offset(w * 0.27f, h * 0.31f), Offset(w * 0.27f, h * 0.48f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.73f, h * 0.31f), Offset(w * 0.73f, h * 0.48f), strokeWidth = sw)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.44f),
            size = Size(w * 0.72f, h * 0.5f),
            cornerRadius = CornerRadius(3.dp.toPx())
        )
    }
}

@Composable
private fun PlayDot() {
    Canvas(modifier = Modifier.size(20.dp)) {
        drawCircle(BlueTheme.Cyan)
        val triangle = Path().apply {
            moveTo(size.width * 0.42f, size.height * 0.3f)
            lineTo(size.width * 0.42f, size.height * 0.7f)
            lineTo(size.width * 0.72f, size.height * 0.5f)
            close()
        }
        drawPath(triangle, DarkInk)
    }
}

// Simbol tak terbatas digambar sendiri (kurva lemniscate), bukan karakter font.
@Composable
private fun InfinityIcon(color: Color) {
    Canvas(modifier = Modifier.size(width = 32.dp, height = 16.dp)) {
        val path = Path()
        val steps = 80
        val a = size.width / 2f - 3.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * 2f * PI.toFloat()
            val s = sin(t)
            val c = cos(t)
            val d = 1f + s * s
            val x = cx + a * c / d
            val y = cy + a * s * c / d
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path,
            color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun TokenCounter(access: AccessResponse, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0xEE071B38))
            .border(1.dp, GoldBorder, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.token),
            contentDescription = null,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        if (access.premiumActive) {
            InfinityIcon(color = BlueTheme.Cyan)
        } else {
            Text(
                text = access.tokenBalance.toString(),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EpisodeCard(episode: Episode, now: Long, state: EpisodeState, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBg)
            .border(1.dp, ChipBg, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Episode " + episode.number,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            val title = episode.title
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    color = SoftText,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = fmtCount(episode.viewCount) + " tonton",
                color = SoftText,
                fontSize = 13.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = episodeDate(episode.publishedAt, now),
                color = SoftText,
                fontSize = 14.sp
            )
            when (state) {
                EpisodeState.Locked -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LockIcon(color = LockGray)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Buka",
                            color = BlueTheme.Cyan,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Image(
                            painter = painterResource(R.drawable.token),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                EpisodeState.Open -> {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayDot()
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Putar",
                            color = BlueTheme.Cyan,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                EpisodeState.Unknown -> {
                    // Tanpa tanda sampai status akses diketahui.
                }
            }
        }
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(BlueTheme.Cyan)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Coba lagi",
            color = DarkInk,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
