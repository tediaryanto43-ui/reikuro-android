package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val RbCard = Color(0xFF1A1E26)
private val RbSoft = Color(0xFFB0B0B0)
private val RbLine = Color(0xFF3A3F4A)

// Jumlah ringkas: 999 tetap, 5400 jadi 5,4K, 1200000 jadi 1,2M.
fun reactionCountText(n: Int): String {
    if (n < 1000) return n.toString()
    val unit = if (n >= 1_000_000) 1_000_000 else 1000
    val letter = if (n >= 1_000_000) "M" else "K"
    val tenths = n / (unit / 10)
    val whole = tenths / 10
    val dec = tenths % 10
    return if (dec == 0) "$whole$letter" else "$whole,$dec$letter"
}

// Ikon jempol (digambar dengan Canvas). down = true untuk jempol ke bawah.
@Composable
private fun ThumbIcon(color: Color, filled: Boolean, down: Boolean) {
    Canvas(
        modifier = Modifier
            .size(22.dp)
            .graphicsLayer { scaleY = if (down) -1f else 1f }
    ) {
        val s = size.width / 24f
        val hand = Path().apply {
            moveTo(8f * s, 10f * s)
            lineTo(12f * s, 3f * s)
            lineTo(13.5f * s, 3.5f * s)
            lineTo(13f * s, 9f * s)
            lineTo(19.5f * s, 9f * s)
            lineTo(21f * s, 10.5f * s)
            lineTo(19.5f * s, 19.5f * s)
            lineTo(18f * s, 21f * s)
            lineTo(8f * s, 21f * s)
            close()
        }
        val line = Stroke(width = 2f * s, join = StrokeJoin.Round)
        val cuffTop = Offset(2f * s, 10f * s)
        val cuffSize = Size(4f * s, 11f * s)
        val cuffRound = CornerRadius(1f * s, 1f * s)
        if (filled) {
            drawPath(hand, color, style = Fill)
            drawRoundRect(color, cuffTop, cuffSize, cuffRound, style = Fill)
        }
        drawPath(hand, color, style = line)
        drawRoundRect(color, cuffTop, cuffSize, cuffRound, style = line)
    }
}

// Pil Suka dan Tidak suka di bawah video. mine: "like", "dislike", atau null.
@Composable
fun ReactionBar(
    likes: Int,
    dislikes: Int,
    mine: String?,
    enabled: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val likeOn = mine == ReactionType.LIKE
    val dislikeOn = mine == ReactionType.DISLIKE
    val likeColor = if (likeOn) OnbGold else RbSoft
    val dislikeColor = if (dislikeOn) OnbGold else RbSoft
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.clip(RoundedCornerShape(50)).background(RbCard),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clickable(enabled = enabled) { onLike() }
                    .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThumbIcon(color = likeColor, filled = likeOn, down = false)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reactionCountText(likes),
                    color = likeColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(RbLine))
            Row(
                modifier = Modifier
                    .clickable(enabled = enabled) { onDislike() }
                    .padding(start = 14.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ThumbIcon(color = dislikeColor, filled = dislikeOn, down = true)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = reactionCountText(dislikes),
                    color = dislikeColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        }
    }
}
