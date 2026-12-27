package id.my.reikuroanime.app

import android.content.res.Resources
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

const val LEGENDARY_CODE = "border-reikuro-legendary"
private const val TURN = (2 * PI).toFloat()

private class Piece(val res: Int, val x: Float, val y: Float, val w: Float, val move: Int, val back: Boolean)

private val PIECES = listOf(
    Piece(R.drawable.legendary_21, -1.28f, -0.45f, 0.85f, 2, true),
    Piece(R.drawable.legendary_25, 1.05f, -0.65f, 1.25f, 3, true),
    Piece(R.drawable.legendary_05, 0.7f, -1.35f, 1.05f, 3, true),
    Piece(R.drawable.legendary_13, -0.95f, 0.85f, 1.5f, 3, true),
    Piece(R.drawable.legendary_14, 0.95f, 0.85f, 1.5f, 3, true),
    Piece(R.drawable.legendary_08, -1.42f, -0.2f, 0.66f, 0, false),
    Piece(R.drawable.legendary_09, 1.42f, -0.25f, 0.6f, 0, false),
    Piece(R.drawable.legendary_11, -1.3f, 0.15f, 0.6f, 0, false),
    Piece(R.drawable.legendary_12, 1.3f, 0.15f, 0.6f, 0, false),
    Piece(R.drawable.legendary_10, 1.33f, 0.2f, 0.62f, 3, false),
    Piece(R.drawable.legendary_06, -1.25f, -0.72f, 0.72f, 0, false),
    Piece(R.drawable.legendary_07, 1.25f, -0.72f, 0.72f, 0, false),
    Piece(R.drawable.legendary_02, -1.02f, -1.15f, 0.85f, 3, false),
    Piece(R.drawable.legendary_03, 1.02f, -1.15f, 0.85f, 3, false),
    Piece(R.drawable.legendary_16, -1.12f, 0.95f, 0.8f, 0, false),
    Piece(R.drawable.legendary_17, 1.12f, 0.95f, 0.8f, 0, false),
    Piece(R.drawable.legendary_19, -0.82f, 1.3f, 0.92f, 3, false),
    Piece(R.drawable.legendary_20, 0.82f, 1.3f, 0.92f, 3, false),
    Piece(R.drawable.legendary_18, 0f, 1.34f, 1.4f, 1, false),
    Piece(R.drawable.legendary_01, 0f, -1.22f, 1.5f, 1, false),
    Piece(R.drawable.legendary_04, 0f, -1.55f, 0.42f, 1, false),
    Piece(R.drawable.legendary_22, 1.4f, 0.62f, 0.48f, 0, false),
    Piece(R.drawable.legendary_24, -1.4f, 0.62f, 0.5f, 2, false)
)

private val art = HashMap<Int, ImageBitmap>()
private fun load(res: Resources, id: Int) = art.getOrPut(id) { ImageBitmap.imageResource(res, id) }

// Ukuran tata letak tetap 1.36x; ornamen boleh melebar sampai 1.85x dan tidak dipotong.
@Composable
fun LegendaryAvatar(avatarUrl: String?, avatarSize: Dp, animate: Boolean) {
    val resources = LocalContext.current.resources
    val images = remember { PIECES.map { load(resources, it.res) } }
    val phase: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "legendary").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
    } else remember { mutableFloatStateOf(0.15f) }
    val area = avatarSize * 1.85f
    Box(Modifier.size(avatarSize * 1.36f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.requiredSize(area)) {
            val r = size.minDimension / 3.7f
            magicCircle(r, phase.value)
            pieces(images, r, phase.value, true)
        }
        RemoteImage(avatarUrl, Modifier.size(avatarSize).clip(CircleShape))
        Canvas(Modifier.requiredSize(area)) {
            val r = size.minDimension / 3.7f
            drawCircle(Color(0xFF00D9FF), r * 1.03f, style = Stroke(r * 0.07f))
            pieces(images, r, phase.value, false)
            lightning(r, phase.value)
        }
    }
}

private fun DrawScope.pieces(images: List<ImageBitmap>, r: Float, p: Float, back: Boolean) {
    PIECES.forEachIndexed { i, piece ->
        if (piece.back != back) return@forEachIndexed
        val image = images[i]
        val wave = sin(TURN * p + i * 0.9f)
        val scale = if (piece.move == 1) 1f + 0.05f * wave else 1f
        val w = piece.w * r * scale
        val h = w * image.height / image.width
        val lift = if (piece.move == 0) wave * r * 0.04f else 0f
        val c = Offset(center.x + piece.x * r, center.y + piece.y * r + lift)
        val alpha = if (piece.move == 2) 0.65f + 0.35f * sin(TURN * p * 2 + i) else 1f
        rotate(if (piece.move == 3) wave * 3f else 0f, c) {
            drawImage(
                image,
                dstOffset = IntOffset((c.x - w / 2).roundToInt(), (c.y - h / 2).roundToInt()),
                dstSize = IntSize(w.roundToInt(), h.roundToInt()),
                alpha = alpha
            )
        }
    }
}

// Pecahan 23: lingkaran sihir berputar.
private fun DrawScope.magicCircle(r: Float, p: Float) {
    drawCircle(Color(0x9900D9FF), r * 1.62f, style = Stroke(r * 0.04f))
    drawCircle(Color(0x88965AFF), r * 1.5f, style = Stroke(r * 0.03f))
    for (i in 0 until 8) {
        val a = TURN * (p + i) / 8f
        drawCircle(Color.White, r * 0.045f, Offset(center.x + cos(a) * r * 1.62f, center.y + sin(a) * r * 1.62f))
    }
}

// Pecahan 15: petir emas berkedip.
private fun DrawScope.lightning(r: Float, p: Float) {
    if ((p * 8).toInt() % 3 != 0) return
    for (side in listOf(-1f, 1f)) {
        var last = Offset(center.x + side * r * 0.7f, center.y - r * 0.95f)
        for (k in 1..5) {
            val a = -0.95f + k * 0.28f
            val d = r * (if (k % 2 == 0) 1.22f else 1.42f)
            val next = Offset(center.x + side * cos(a) * d, center.y + sin(a) * d)
            drawLine(Color(0xFFFFD45A), last, next, r * 0.045f, StrokeCap.Round)
            last = next
        }
    }
}
