package id.my.reikuroanime.app

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

internal class CatalogSectionConfig(
    @StringRes val title: Int,
    val icon: Int,
    val tint: Color,
    @StringRes val action: Int? = null
)

internal object HomeCatalogSections {
    val Resume = CatalogSectionConfig(R.string.home_resume, 0, Color(0xFF38BDF8), R.string.home_history)
    val Update = CatalogSectionConfig(R.string.home_update, 1, Color(0xFF22C55E), R.string.home_see_all)
    val Popular = CatalogSectionConfig(R.string.home_popular, 2, Color(0xFFF97316))
    val Week = CatalogSectionConfig(R.string.home_week, 3, Color(0xFFA855F7), R.string.home_see_all)
    val Newest = CatalogSectionConfig(R.string.home_newest, 4, Color(0xFFEC4899), R.string.home_see_all)
}

@Composable
internal fun CatalogHeader(config: CatalogSectionConfig, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 26.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CatalogIcon(config.icon, config.tint)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(config.title),
            color = Color.White,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        val action = config.action
        if (action != null && onAction != null) {
            Text(
                text = stringResource(action),
                color = Color(0xFF60A5FA),
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                modifier = Modifier.clickable(onClick = onAction).padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }
}

// 0 riwayat, 1 petir, 2 api, 3 grafik naik, 4 baru
@Composable
private fun CatalogIcon(kind: Int, tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 24f
        val line = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun shape(vararg v: Float) = Path().apply {
            moveTo(v[0] * u, v[1] * u)
            var i = 2
            while (i < v.size) {
                lineTo(v[i] * u, v[i + 1] * u)
                i += 2
            }
        }
        when (kind) {
            0 -> {
                drawArc(tint, -150f, 300f, false, Offset(3f * u, 3f * u), Size(18f * u, 18f * u), style = line)
                drawPath(shape(3f, 3f, 4.2f, 7.5f, 8.7f, 7.5f), tint, style = line)
                drawPath(shape(12f, 7.5f, 12f, 12f, 15.5f, 14f), tint, style = line)
            }
            1 -> drawPath(shape(13f, 2f, 4f, 14f, 11f, 14f, 10f, 22f, 20f, 9f, 13f, 9f).apply { close() }, tint)
            2 -> {
                val p = Path().apply {
                    moveTo(13f * u, 2f * u)
                    cubicTo(14f * u, 7f * u, 20f * u, 9f * u, 20f * u, 15f * u)
                    cubicTo(20f * u, 19f * u, 16.5f * u, 22f * u, 12f * u, 22f * u)
                    cubicTo(7.5f * u, 22f * u, 4f * u, 19f * u, 4f * u, 14.5f * u)
                    cubicTo(4f * u, 11f * u, 6f * u, 9f * u, 8f * u, 7.5f * u)
                    cubicTo(8f * u, 10f * u, 9f * u, 11.5f * u, 10.5f * u, 12f * u)
                    cubicTo(10f * u, 8f * u, 11f * u, 4.5f * u, 13f * u, 2f * u)
                    close()
                }
                drawPath(p, tint)
            }
            3 -> {
                drawPath(shape(3f, 17f, 9f, 11f, 13f, 15f, 21f, 7f), tint, style = line)
                drawPath(shape(15f, 7f, 21f, 7f, 21f, 13f), tint, style = line)
            }
            else -> {
                drawPath(shape(12f, 2f, 15f, 5f, 19f, 5f, 19f, 9f, 22f, 12f, 19f, 15f, 19f, 19f, 15f, 19f, 12f, 22f, 9f, 19f, 5f, 19f, 5f, 15f, 2f, 12f, 5f, 9f, 5f, 5f, 9f, 5f).apply { close() }, tint, style = line)
                drawPath(shape(12f, 8f, 12f, 13f), tint, style = line)
                drawCircle(tint, 1.3f * u, Offset(12f * u, 16f * u))
            }
        }
    }
}

@Composable
internal fun RatingBadge(rating: Double, modifier: Modifier = Modifier, pad: androidx.compose.ui.unit.Dp = 5.dp) {
    Row(
        modifier = modifier.padding(pad).clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC070B14)).padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(11.dp)) {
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
            drawPath(p, BlueTheme.Gold)
        }
        Spacer(Modifier.width(3.dp))
        Text(String.format(Locale.US, "%.2f", rating), color = androidx.compose.ui.graphics.Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun PosterScrim() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to Color(0x80000000), 0.3f to Color.Transparent,
                0.55f to Color.Transparent, 1f to Color(0xD9000000)
            )
        )
    )
}

@Composable
internal fun TrendingRow(list: List<WeekAnime>, onOpen: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(list) { index, anime ->
            Column(Modifier.width(124.dp).clickable { onOpen(anime.slug) }) {
                Box(Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(14.dp)).background(HomeCard)) {
                    RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                    PosterScrim()
                    anime.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd)) }
                    Text(
                        text = (index + 1).toString(),
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 4.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(anime.title, color = Color.White, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun NewArrivalsGrid(list: List<AnimeSummary>, onOpen: (String) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(list) { _, anime ->
            Box(
                Modifier.width(200.dp).height(112.dp).clip(RoundedCornerShape(14.dp))
                    .background(HomeCard).clickable { onOpen(anime.slug) }
            ) {
                RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                PosterScrim()
                anime.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd)) }
                Text(
                    anime.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                )
            }
        }
    }
}
