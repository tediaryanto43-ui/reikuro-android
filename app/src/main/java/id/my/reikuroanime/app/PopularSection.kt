package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val PopCard = BlueTheme.BgAlt

// Popular Now: #1 kartu besar tetap, peringkat 2-10 digeser ke samping.
@Composable
internal fun PopularSection(list: List<PopularAnime>, onOpen: (String) -> Unit) {
    if (list.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        CatalogHeader(HomeCatalogSections.Popular)
        PopFirstCard(list.first(), onOpen)
        val rest = list.drop(1).take(9)
        if (rest.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.padding(top = 12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(rest, key = { it.id }) { anime -> PopSmallCard(anime, onOpen) }
            }
        }
    }
}

@Composable
private fun PopFirstCard(anime: PopularAnime, onOpen: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(188.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PopCard)
            .clickable { onOpen(anime.slug) }
            .padding(10.dp)
    ) {
        Box(Modifier.width(118.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))) {
            RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
            PosterScrim()
            anime.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd)) }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = "#1",
                color = HomeGold,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic
            )
            Text(
                text = anime.title.uppercase(),
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Black,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            anime.episodeCount?.let {
                Text("$it Eps", color = HomeGold, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun PopSmallCard(anime: PopularAnime, onOpen: (String) -> Unit) {
    Column(
        modifier = Modifier
            .width(124.dp)
            .clickable { onOpen(anime.slug) }
    ) {
        Box(modifier = Modifier.width(124.dp).height(160.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(112.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PopCard)
            ) {
                RemoteImage(anime.posterUrl, Modifier.fillMaxSize())
                PosterScrim()
                anime.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopEnd)) }
                anime.episodeCount?.let {
                    Box(modifier = Modifier.align(Alignment.BottomEnd).popChip()) {
                        Text("$it Eps", color = HomeGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            PopRankNumber(anime.rank, Modifier.align(Alignment.BottomStart))
        }
        Text(
            text = anime.title,
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp, top = 6.dp)
        )
    }
}

private fun Modifier.popChip(): Modifier = this
    .padding(5.dp)
    .clip(RoundedCornerShape(6.dp))
    .background(Color(0xB3000000))
    .padding(horizontal = 5.dp, vertical = 2.dp)

// Angka peringkat besar, tebal, miring, menimpa kiri bawah poster.
@Composable
private fun PopRankNumber(rank: Int, modifier: Modifier) {
    Canvas(modifier = modifier.size(width = 36.dp, height = 38.dp)) {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = HomeGold.toArgb()
            textSize = 40.dp.toPx()
            typeface = android.graphics.Typeface.create(
                "sans-serif-condensed",
                android.graphics.Typeface.BOLD_ITALIC
            )
            setShadowLayer(4.dp.toPx(), 0f, 0f, android.graphics.Color.BLACK)
        }
        drawIntoCanvas {
            it.nativeCanvas.drawText(rank.toString(), 0f, size.height - 2.dp.toPx(), paint)
        }
    }
}

