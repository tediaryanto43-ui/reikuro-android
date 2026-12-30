package id.my.reikuroanime.app

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.Bitmap
import coil3.request.transformations
import coil3.transform.Transformation
import androidx.compose.foundation.Canvas
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.size.Precision
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal val HomeBg = BlueTheme.Bg
internal val HomeGold = BlueTheme.Electric
internal val HomeCard = BlueTheme.BgAlt
internal val HomeDim = BlueTheme.Soft
private val HomeGreen = Color(0xFF22C55E)
private val HomeInk = BlueTheme.Text

// Gambar dari alamat web; kalau kosong atau belum selesai dimuat tampil latar emas gelap.
@Composable
internal fun RemoteImage(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(BlueTheme.Panel, BlueTheme.BgAlt))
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

// Selisih detik dari sekarang ke teks waktu ISO server (UTC); null kalau gagal dibaca.
internal fun homeAgeSeconds(iso: String): Long? {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        val then = fmt.parse(iso.take(19))?.time ?: return null
        (System.currentTimeMillis() - then) / 1000
    } catch (e: Exception) {
        null
    }
}

internal fun homeTimeAgo(iso: String): String {
    val diff = homeAgeSeconds(iso) ?: return ""
    return when {
        diff < 60 -> "Baru saja"
        diff < 3600 -> "${diff / 60} menit lalu"
        diff < 86400 -> "${diff / 3600} jam lalu"
        else -> "${diff / 86400} hari lalu"
    }
}

internal fun homeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour in 4..10 -> "Selamat Pagi"
        hour in 11..14 -> "Selamat Siang"
        hour in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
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

// Centang biru: hanya untuk akun Premium aktif.
@Composable
private fun PremiumBadge() {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = Color(0xFF2563EB))
        val p = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.68f)
            lineTo(w * 0.74f, h * 0.34f)
        }
        drawPath(
            p,
            Color.White,
            style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun HomeHeader(
    name: String,
    premium: Boolean,
    avatarUrl: String?,
    onSearch: () -> Unit,
    onBell: () -> Unit,
    unread: Int = 0
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val border = MyDecor.border
        if (border != null) DecorAvatar(border, avatarUrl, 40.dp, name, HomeGold)
        else Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(HomeGold),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = HomeInk,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            if (avatarUrl != null) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = homeGreeting(), color = Color(0xCCFFFFFF), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f, fill = false)) { NameText(MyDecor.name, name, 16.sp) }
                if (premium) {
                    Spacer(modifier = Modifier.width(6.dp))
                    PremiumBadge()
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(BlueTheme.BgAlt)
                .border(1.dp, BlueTheme.Deep, RoundedCornerShape(24.dp))
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                HeaderIconButton(1, onBell)
                if (unread > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp)
                            .clip(CircleShape)
                            .background(HomeGold)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = if (unread > 99) "99+" else unread.toString(),
                            color = HomeInk,
                            fontSize = 9.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            HeaderIconButton(0, onSearch)
        }
    }
}

@Composable
private fun StatusChip(status: String) {
    val label: String
    val fg: Color
    when (status) {
        "ongoing" -> {
            label = "ONGOING"
            fg = HomeGreen
        }
        "completed" -> {
            label = "COMPLETED"
            fg = Color(0xFF64B5F6)
        }
        else -> {
            label = "UPCOMING"
            fg = HomeGold
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fg.copy(alpha = 0.18f))
            .border(1.dp, fg, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text = label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WatchNowButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(HomeGold)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(11.dp)) {
            val p = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, size.height / 2f)
                lineTo(0f, size.height)
                close()
            }
            drawPath(p, HomeInk)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Watch Now",
            color = HomeInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// Banner: kartu membulat pendek (gambar lebar) yang bisa digeser, titik indikator di bawahnya.
@Composable
internal fun FeaturedBanner(
    items: List<AnimeSummary>,
    pagerState: PagerState,
    onOpen: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) { page ->
            val anime = items[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpen(anime.slug) }
            ) {
                RemoteImage(anime.bannerUrl ?: anime.posterUrl, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x00000000),
                                    Color(0x33000000),
                                    Color(0xF2000000)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = anime.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(anime.status)
                        val genre = anime.genres.firstOrNull()
                        if (genre != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = genre.name.lowercase(Locale.ROOT),
                                color = HomeGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    WatchNowButton { onOpen(anime.slug) }
                }
            }
        }
        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.Center,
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
                            .background(if (active) HomeGold else Color(0x55FFFFFF))
                    )
                }
            }
        }
    }
}

@Composable
internal fun SectionTitle(title: String, onSeeAll: (() -> Unit)? = null, pillLabel: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 12.dp),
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
                text = pillLabel ?: "See All",
                color = HomeGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
    }
}

// Continue Watching: kartu landscape, ikon putar di tengah, garis progres emas di bawah.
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
            val minutesLeft = if (duration > 0) {
                ((duration - item.progressSeconds) / 60).coerceAtLeast(1)
            } else {
                0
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
                            Brush.verticalGradient(listOf(Color(0x33000000), Color(0xE6000000)))
                        )
                )
                if (minutesLeft > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC000000))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$minutesLeft min left",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x99000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val p = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, size.height / 2f)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = "Episode " + item.episode.number,
                        color = HomeGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = item.anime.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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

// New Episode: grid 3 kolom berisi poster, label Updated!, nomor episode, dan waktu relatif.
@Composable
internal fun NewEpisodeGrid(list: List<LatestEpisode>, onOpen: (String) -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        list.take(9).chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { ep ->
                    val fresh = (homeAgeSeconds(ep.publishedAt) ?: Long.MAX_VALUE) < 86400L
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpen(ep.anime.slug) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HomeCard)
                        ) {
                            RemoteImage(
                                ep.anime.posterUrl ?: ep.thumbnailUrl,
                                Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xE6000000))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            ) {
                                if (fresh) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(HomeGold)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Updated!",
                                            color = HomeInk,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = "Ep " + ep.number,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = homeTimeAgo(ep.publishedAt),
                                    color = Color(0xFFCCCCCC),
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ep.anime.title,
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// Ikon mata kecil (digambar Canvas) untuk jumlah views.
@Composable
private fun ViewsEye(color: Color, iconSize: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        drawOval(
            color = color,
            topLeft = Offset(0f, h * 0.2f),
            size = Size(w, h * 0.6f),
            style = Stroke(width = w * 0.12f)
        )
        drawCircle(color = color, radius = w * 0.16f, center = Offset(w / 2f, h / 2f))
    }
}

// Ikon bintang kecil (digambar Canvas) untuk rating.
@Composable
private fun StarIcon(color: Color, iconSize: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val cx = size.width / 2f
        val cy = size.height * 0.53f
        val r = size.width / 2f
        val p = Path()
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

// Angka views singkat: 950, 7.6K, 23.1K, 1.2M.
private fun shortViews(n: Long): String {
    return when {
        n >= 1_000_000L -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000L -> String.format(Locale.US, "%.1fK", n / 1_000.0)
        else -> n.toString()
    }
}

// Kartu New Update Anime: badge New, rating, Eps di dalam poster; views dan judul di bawah.
@Composable
private fun NewUpdateCard(
    ep: LatestEpisode,
    modifier: Modifier,
    onOpen: (String) -> Unit
) {
    val fresh = (homeAgeSeconds(ep.publishedAt) ?: Long.MAX_VALUE) < 86400L
    val rating = ep.anime.rating
    Column(modifier = modifier.clickable { onOpen(ep.anime.slug) }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(HomeCard)
        ) {
            RemoteImage(ep.anime.posterUrl ?: ep.thumbnailUrl, Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC000000)),
                            startY = 200f
                        )
                    )
            )
            if (fresh) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomEnd = 12.dp))
                        .background(Color(0xFF2563EB))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "New",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (rating != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(bottomStart = 10.dp))
                        .background(Color(0x99000000))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StarIcon(HomeGold, 12.dp)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f", rating),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "Eps " + ep.number,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 8.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ViewsEye(BlueTheme.Soft, 13.dp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = shortViews(ep.totalViews) + " views",
                color = BlueTheme.Soft,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = ep.anime.title,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// Satu baris grid New Update Anime, dipakai langsung di LazyColumn.
@Composable
internal fun NewEpisodeRow(
    rowItems: List<LatestEpisode>,
    columns: Int,
    onOpen: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rowItems.forEach { ep ->
            NewUpdateCard(ep, Modifier.weight(1f), onOpen)
        }
        repeat(columns - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

// Popular Now: kartu landscape yang bisa digeser, berisi status, judul, dan genre.
@Composable
internal fun PopularRow(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list) { anime ->
            Box(
                modifier = Modifier
                    .width(250.dp)
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(HomeCard)
                    .clickable { onOpen(anime.slug) }
            ) {
                RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x22000000), Color(0xE6000000)))
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    StatusChip(anime.status)
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = anime.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = homeSubtitle(anime)
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            color = HomeGold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

// Trending This Week: poster dengan nomor peringkat besar berwarna emas.
@Composable
internal fun TrendingRow(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(list) { index, anime ->
            Column(
                modifier = Modifier
                    .width(124.dp)
                    .clickable { onOpen(anime.slug) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HomeCard)
                ) {
                    RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC000000))
                                )
                            )
                    )
                    Text(
                        text = "" + (index + 1),
                        color = HomeGold,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = anime.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// New Arrivals: kartu landscape dalam dua baris, bisa digeser ke samping.
@Composable
internal fun NewArrivalsGrid(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(list.chunked(2)) { pair ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { anime ->
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(112.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HomeCard)
                            .clickable { onOpen(anime.slug) }
                    ) {
                        RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x22000000), Color(0xE6000000))
                                    )
                                )
                        )
                        Text(
                            text = anime.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun NavIcon(kind: Int, color: Color) {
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

// Blok atas Beranda: latar buram mengikuti slide aktif, lalu header dan banner.
@Composable
internal fun HomeHero(
    items: List<AnimeSummary>,
    pagerState: PagerState,
    onOpen: (String) -> Unit,
    header: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
        header()
        if (items.isNotEmpty()) {
            FeaturedBanner(items, pagerState, onOpen)
        }
    }
}

// Latar di BELAKANG daftar: ikut tergulir, tetapi tidak ikut ditarik saat mentok.
@Composable
internal fun HomeBackdrop(items: List<AnimeSummary>, pagerState: PagerState, listState: LazyListState) {
    val active = items.getOrNull(pagerState.currentPage)
    val context = LocalContext.current
    val atas = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(atas + 315.dp)
            // Posisi dibaca di lapisan gambar, jadi gulir tidak menyusun ulang layar.
            .graphicsLayer {
                val pertama = listState.firstVisibleItemIndex == 0
                translationY = if (pertama) -listState.firstVisibleItemScrollOffset.toFloat() else 0f
                alpha = if (pertama) 1f else 0f
            }
            .clipToBounds()
    ) {
        Crossfade(
            targetState = active?.let { it.bannerUrl ?: it.posterUrl },
            animationSpec = tween(500),
            label = "latar",
            modifier = Modifier.fillMaxSize().padding(bottom = 2.dp)
        ) { url ->
            if (url != null) {
                val request = remember(url) {
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(64, 64)
                        .precision(Precision.EXACT)
                        .transformations(BlurLatar())
                        .memoryCacheKey("bg64:" + url)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        // Tint biru gelap supaya warna poster tenang.
        Box(modifier = Modifier.fillMaxSize().background(BlueTheme.BgAlt.copy(alpha = 0.45f)))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to HomeBg.copy(alpha = 0.45f),
                        0.45f to HomeBg.copy(alpha = 0.30f),
                        0.75f to HomeBg.copy(alpha = 0.65f),
                        0.95f to HomeBg,
                        1f to HomeBg
                    )
                )
        )
    }
}

// Buramkan gambar kecil sekali saja; hasilnya disimpan di cache Coil.
private class BlurLatar : Transformation() {
    override val cacheKey: String = "blur-latar-10x3"

    override suspend fun transform(input: Bitmap, size: coil3.size.Size): Bitmap {
        val w = input.width
        val h = input.height
        val src = IntArray(w * h)
        val tmp = IntArray(w * h)
        input.getPixels(src, 0, w, 0, 0, w, h)
        repeat(3) {
            blurBaris(src, tmp, w, h, 10)
            blurBaris(tmp, src, h, w, 10)
        }
        return Bitmap.createBitmap(src, w, h, Bitmap.Config.ARGB_8888)
    }
}

// Rata-rata tiap baris; hasil ditulis terbalik sumbu (baris jadi kolom).
private fun blurBaris(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val n = r * 2 + 1
    for (y in 0 until h) {
        for (x in 0 until w) {
            var merah = 0
            var hijau = 0
            var biru = 0
            for (k in -r..r) {
                val c = src[y * w + (x + k).coerceIn(0, w - 1)]
                merah += c shr 16 and 0xFF
                hijau += c shr 8 and 0xFF
                biru += c and 0xFF
            }
            dst[x * h + y] = (0xFF shl 24) or (merah / n shl 16) or (hijau / n shl 8) or (biru / n)
        }
    }
}
