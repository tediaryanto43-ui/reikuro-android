package id.my.reikuroanime.app

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.CancellationException

private val DetailBg = Color(0xFF0F1115)
private val CardBg = Color(0xFF1A1E26)
private val ChipBg = Color(0xFF262A33)
private val SoftText = Color(0xFFB0B0B0)
private val GoldBorder = Color(0xFF6B4E1E)
private val DarkInk = Color(0xFF1A1208)

private val DAY_NAMES = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
private val ISO_PATTERNS = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")

private sealed interface DetailState {
    data object Loading : DetailState
    data class Success(val detail: AnimeDetail, val episodes: List<Episode>) : DetailState
    data class Failure(val message: String) : DetailState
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
fun AnimeDetailScreen(slug: String, onBack: () -> Unit) {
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
            DetailState.Failure(e.message ?: "Gagal memuat data.")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailBg)
    ) {
        when (val s = state) {
            is DetailState.Loading -> Text(
                text = "Memuat...",
                color = SoftText,
                modifier = Modifier.align(Alignment.Center)
            )
            is DetailState.Failure -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = s.message, color = Color.White, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                RetryButton(onClick = { reloadKey++ })
            }
            is DetailState.Success -> DetailContent(s.detail, s.episodes)
        }
        BackButton(
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
        )
    }
}

@Composable
private fun DetailContent(detail: AnimeDetail, episodes: List<Episode>) {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    var ascending by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }
    var overflow by remember { mutableStateOf(false) }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = navBottom + 24.dp)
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
                                    listOf(Color(0xFF2A2110), Color(0xFF15110C))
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
                val year = detail.releaseYear
                if (year != null) InfoChip(year.toString())
                InfoChip(statusLabel(detail.status))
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
            Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
                WatchButton(
                    onClick = {
                        Toast.makeText(context, "Segera hadir", Toast.LENGTH_SHORT).show()
                    }
                )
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
                            color = OnbGold,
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
                    EpisodeCard(episode, now)
                }
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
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
            .background(Color(0xFF211A0B))
            .border(1.dp, GoldBorder, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF3A2C10)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val sw = 2.dp.toPx()
                drawRoundRect(
                    color = OnbGold,
                    topLeft = Offset(sw / 2f, sw * 1.5f),
                    size = Size(size.width - sw, size.height - sw * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = Stroke(width = sw)
                )
                drawLine(
                    OnbGold,
                    Offset(sw / 2f, size.height * 0.38f),
                    Offset(size.width - sw / 2f, size.height * 0.38f),
                    strokeWidth = sw
                )
                drawLine(
                    OnbGold,
                    Offset(size.width * 0.3f, 0f),
                    Offset(size.width * 0.3f, sw * 2.5f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    OnbGold,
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
                Text(text = line2, color = OnbGold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun InfoChip(text: String, outlined: Boolean = false) {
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
            color = if (outlined) Color(0xFFE6B450) else Color(0xFFD0D0D0),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun WatchButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(OnbGold)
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
            drawPath(triangle, OnbGold)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Mulai Tonton",
            color = DarkInk,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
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
        SmallChevron(up = ascending, color = OnbGold)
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
private fun EpisodeCard(episode: Episode, now: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardBg)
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
        Text(
            text = episodeDate(episode.publishedAt, now),
            color = SoftText,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun RetryButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(OnbGold)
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
