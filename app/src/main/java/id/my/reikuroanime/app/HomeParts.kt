package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal val HomeBg = Color(0xFF0C0C0C)
internal val HomeGold = Color(0xFFFFB300)
internal val HomeCard = Color(0xFF1A1A1A)
internal val HomeDim = Color(0xFF9A9A9A)

private val NAV_LABELS = listOf("Home", "Jadwal", "Jelajah", "Koleksi", "Profil")

// Gambar dari alamat web; kalau kosong atau belum selesai dimuat tampil latar emas gelap.
@Composable
internal fun RemoteImage(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFF2A2110), Color(0xFF14110A)))
        )
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

// Waktu relatif dari teks waktu ISO server (UTC), misalnya 2 jam lalu.
internal fun homeTimeAgo(iso: String): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        val then = fmt.parse(iso.take(19))?.time ?: return ""
        val diff = (System.currentTimeMillis() - then) / 1000
        when {
            diff < 60 -> "Baru saja"
            diff < 3600 -> "${diff / 60} menit lalu"
            diff < 86400 -> "${diff / 3600} jam lalu"
            else -> "${diff / 86400} hari lalu"
        }
    } catch (e: Exception) {
        ""
    }
}

// Baris kecil di bawah judul: sampai 3 genre, kalau tidak ada genre maka status.
internal fun homeSubtitle(anime: AnimeSummary): String {
    if (anime.genres.isNotEmpty()) {
        return anime.genres.take(3).joinToString(" • ") { it.name }
    }
    return when (anime.status) {
        "ongoing" -> "Berlangsung"
        "completed" -> "Selesai"
        "upcoming" -> "Segera tayang"
        else -> ""
    }
}

@Composable
private fun HeaderIconButton(kind: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val sw = w * 0.09f
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            if (kind == 0) {
                // Kaca pembesar
                drawCircle(
                    color = Color.White,
                    radius = w * 0.28f,
                    center = Offset(w * 0.44f, h * 0.44f),
                    style = stroke
                )
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.64f, h * 0.64f),
                    end = Offset(w * 0.86f, h * 0.86f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            } else {
                // Lonceng
                val p = Path().apply {
                    moveTo(w * 0.2f, h * 0.72f)
                    lineTo(w * 0.8f, h * 0.72f)
                    lineTo(w * 0.7f, h * 0.6f)
                    lineTo(w * 0.7f, h * 0.42f)
                    cubicTo(w * 0.7f, h * 0.18f, w * 0.3f, h * 0.18f, w * 0.3f, h * 0.42f)
                    lineTo(w * 0.3f, h * 0.6f)
                    close()
                }
                drawPath(p, Color.White, style = stroke)
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.42f, h * 0.86f),
                    end = Offset(w * 0.58f, h * 0.86f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
internal fun HomeHeader(onSearch: () -> Unit, onBell: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(HomeBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.logo_r),
            contentDescription = null,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Reikuro",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.weight(1f))
        HeaderIconButton(0, onSearch)
        Spacer(modifier = Modifier.width(4.dp))
        HeaderIconButton(1, onBell)
    }
}

@Composable
internal fun FeaturedBanner(items: List<AnimeSummary>, onOpen: (String) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            val anime = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onOpen(anime.slug) }
            ) {
                RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x000C0C0C),
                                    Color(0x330C0C0C),
                                    Color(0xE60C0C0C),
                                    HomeBg
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, end = 20.dp, bottom = 40.dp)
                ) {
                    Text(
                        text = anime.title,
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = homeSubtitle(anime)
                    if (subtitle.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            color = Color(0xFFDDDDDD),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(HomeGold)
                            .clickable { onOpen(anime.slug) }
                            .padding(horizontal = 22.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(14.dp)) {
                            val p = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, size.height / 2f)
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(p, Color(0xFF1A1200))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mulai Tonton",
                            color = Color(0xFF1A1200),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (active) HomeGold else Color(0x66FFFFFF))
                    )
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(title: String, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(HomeGold)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.weight(1f))
        if (onSeeAll != null) {
            Text(
                text = "Lihat Semua",
                color = HomeGold,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onSeeAll)
            )
        }
    }
}

// Lanjutkan Nonton: kartu landscape dengan garis progres emas di bawah.
@Composable
internal fun ContinueRow(list: List<WatchItem>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list) { item ->
            val duration = item.durationSeconds ?: 0
            val fraction = if (duration > 0) {
                (item.progressSeconds.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                modifier = Modifier
                    .width(250.dp)
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HomeCard)
                    .clickable { onOpen(item.anime.slug) }
            ) {
                RemoteImage(
                    item.episode.thumbnailUrl ?: item.anime.posterUrl,
                    Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = item.anime.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Episode " + item.episode.number,
                        color = HomeGold,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color(0x55FFFFFF))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(fraction)
                        .height(3.dp)
                        .background(HomeGold)
                )
            }
        }
    }
}

// Baru Tayang: satu episode terbaru per anime, waktu relatif berwarna emas.
@Composable
internal fun LatestRow(list: List<LatestEpisode>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list) { ep ->
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .clickable { onOpen(ep.anime.slug) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HomeCard)
                ) {
                    RemoteImage(ep.thumbnailUrl ?: ep.anime.posterUrl, Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(HomeGold)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "EP " + ep.number,
                            color = Color(0xFF1A1200),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = ep.anime.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = homeTimeAgo(ep.publishedAt),
                    color = HomeGold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// Lagi Ramai: daftar vertikal dengan nomor peringkat besar berwarna emas.
@Composable
internal fun RankedList(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        list.forEachIndexed { index, anime ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpen(anime.slug) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "" + (index + 1),
                    color = HomeGold,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(48.dp)
                )
                RemoteImage(
                    anime.posterUrl,
                    Modifier
                        .width(56.dp)
                        .height(80.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = anime.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = homeSubtitle(anime)
                    if (subtitle.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            color = HomeDim,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// Anime Baru: baris poster horizontal.
@Composable
internal fun PosterRow(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list) { anime ->
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .clickable { onOpen(anime.slug) }
            ) {
                RemoteImage(
                    anime.posterUrl,
                    Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = anime.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NavIcon(kind: Int, color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            0 -> {
                // Rumah
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.48f)
                    lineTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.88f, h * 0.48f)
                    moveTo(w * 0.22f, h * 0.42f)
                    lineTo(w * 0.22f, h * 0.84f)
                    lineTo(w * 0.78f, h * 0.84f)
                    lineTo(w * 0.78f, h * 0.42f)
                }
                drawPath(p, color, style = stroke)
            }
            1 -> {
                // Kalender
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.14f, h * 0.2f),
                    size = Size(w * 0.72f, h * 0.66f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.14f, h * 0.42f),
                    end = Offset(w * 0.86f, h * 0.42f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.34f, h * 0.1f),
                    end = Offset(w * 0.34f, h * 0.28f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.66f, h * 0.1f),
                    end = Offset(w * 0.66f, h * 0.28f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            2 -> {
                // Kompas
                drawCircle(
                    color = color,
                    radius = w * 0.38f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = stroke
                )
                val needle = Path().apply {
                    moveTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 0.54f, h * 0.54f)
                    lineTo(w * 0.36f, h * 0.64f)
                    lineTo(w * 0.46f, h * 0.46f)
                    close()
                }
                drawPath(needle, color, style = stroke)
            }
            3 -> {
                // Penanda simpan
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.14f)
                    lineTo(w * 0.72f, h * 0.14f)
                    lineTo(w * 0.72f, h * 0.86f)
                    lineTo(w * 0.5f, h * 0.68f)
                    lineTo(w * 0.28f, h * 0.86f)
                    close()
                }
                drawPath(p, color, style = stroke)
            }
            else -> {
                // Profil
                drawCircle(
                    color = color,
                    radius = w * 0.18f,
                    center = Offset(w * 0.5f, h * 0.32f),
                    style = stroke
                )
                val p = Path().apply {
                    moveTo(w * 0.2f, h * 0.88f)
                    cubicTo(w * 0.2f, h * 0.6f, w * 0.8f, h * 0.6f, w * 0.8f, h * 0.88f)
                }
                drawPath(p, color, style = stroke)
            }
        }
    }
}

// Bar bawah rata: garis emas tipis di atas ikon yang aktif.
@Composable
internal fun HomeBottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF121212))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0x22FFFFFF))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 4.dp)
        ) {
            NAV_LABELS.forEachIndexed { index, label ->
                val active = index == selected
                val tint = if (active) HomeGold else Color(0xFF8A8A8A)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                        .padding(bottom = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(2.dp)
                            .background(if (active) HomeGold else Color.Transparent)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NavIcon(index, tint)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(text = label, color = tint, fontSize = 10.sp)
                }
            }
        }
    }
}
