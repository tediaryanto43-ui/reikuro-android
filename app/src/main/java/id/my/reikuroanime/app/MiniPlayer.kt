package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import kotlin.math.max
import kotlin.math.roundToInt

// Kotak video kecil yang mengambang di atas layar lain. Memakai pemutar yang sama dengan layar Watch.
@OptIn(UnstableApi::class)
@Composable
fun MiniPlayer(player: ExoPlayer, playing: Boolean, onExpand: () -> Unit, onClose: () -> Unit) {
    val density = LocalDensity.current
    val conf = LocalConfiguration.current
    val wPx = with(density) { 200.dp.toPx() }
    val hPx = with(density) { 112.dp.toPx() }
    val screenW = with(density) { conf.screenWidthDp.dp.toPx() }
    val screenH = with(density) { conf.screenHeightDp.dp.toPx() }
    val margin = with(density) { 12.dp.toPx() }
    val bottomGap = with(density) { 96.dp.toPx() }
    val maxX = max(0f, screenW - wPx)
    val maxY = max(0f, screenH - hPx)
    var ox by remember { mutableFloatStateOf(max(0f, screenW - wPx - margin)) }
    var oy by remember { mutableFloatStateOf(max(0f, screenH - hPx - bottomGap)) }
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .offset { IntOffset(ox.roundToInt(), oy.roundToInt()) }
            .size(200.dp, 112.dp)
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, OnbGold.copy(alpha = 0.6f), shape)
            .pointerInput(Unit) {
                detectDragGestures { change, drag ->
                    change.consume()
                    ox = (ox + drag.x).coerceIn(0f, maxX)
                    oy = (oy + drag.y).coerceIn(0f, maxY)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onExpand() })
            }
    ) {
        ContentFrame(
            player = player,
            modifier = Modifier.fillMaxSizeMini(),
            contentScale = ContentScale.Fit
        )

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x99000000))
                .clickable { if (playing) player.pause() else player.play() }
        ) {
            Canvas(modifier = Modifier.size(40.dp)) {
                val w = size.width
                val h = size.height
                if (playing) {
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.32f, h * 0.28f),
                        size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.44f)
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.56f, h * 0.28f),
                        size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.44f)
                    )
                } else {
                    val p = Path().apply {
                        moveTo(w * 0.38f, h * 0.27f)
                        lineTo(w * 0.74f, h * 0.5f)
                        lineTo(w * 0.38f, h * 0.73f)
                        close()
                    }
                    drawPath(p, Color.White)
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x99000000))
                .clickable { onClose() }
        ) {
            Canvas(modifier = Modifier.size(28.dp)) {
                val w = size.width
                val h = size.height
                val sw = 2.dp.toPx()
                drawLine(Color.White, Offset(w * 0.32f, h * 0.32f), Offset(w * 0.68f, h * 0.68f), sw, StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.68f, h * 0.32f), Offset(w * 0.32f, h * 0.68f), sw, StrokeCap.Round)
            }
        }
    }
}

private fun Modifier.fillMaxSizeMini(): Modifier = this.then(Modifier.size(200.dp, 112.dp))
