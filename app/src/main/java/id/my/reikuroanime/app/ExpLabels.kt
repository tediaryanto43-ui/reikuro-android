package id.my.reikuroanime.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Angka dengan titik pemisah ribuan (tanpa Locale supaya hasilnya selalu sama).
private fun expFormat(value: Long): String {
    val digits = value.toString()
    val sb = StringBuilder()
    for (i in digits.indices) {
        if (i > 0 && (digits.length - i) % 3 == 0) sb.append('.')
        sb.append(digits[i])
    }
    return sb.toString()
}

// Ornamen belah ketupat kecil, digambar dengan Canvas.
@Composable
private fun ExpDiamond(modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2f, 0f)
            lineTo(w, h / 2f)
            lineTo(w / 2f, h)
            lineTo(0f, h / 2f)
            close()
        }
        drawPath(path, HomeGold)
    }
}

// Label Level: angka level jadi elemen utama, bingkai emas dengan ornamen.
@Composable
fun LevelLabel(level: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    val text = expFormat(level.toLong())
    val numberSize = when {
        text.length <= 3 -> 26.sp
        text.length <= 6 -> 22.sp
        else -> 18.sp
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A2108), Color(0xFF141006))))
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(HomeGold, Color(0xFF7A5600), HomeGold)),
                shape
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExpDiamond(Modifier.size(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "LEVEL",
                color = HomeGold,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = numberSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        ExpDiamond(Modifier.size(8.dp))
    }
}

// Label EXP: total EXP, bar progres, EXP saat ini per target, dan persen.
@Composable
fun ExpLabel(exp: ProfileExpResponse, modifier: Modifier = Modifier) {
    val toNext = exp.expToNext
    val maxed = exp.isMaxLevel || toNext == null
    val span = if (maxed) 0L else exp.currentLevelExp + (toNext ?: 0L)
    val fraction = when {
        maxed -> 1f
        span > 0L -> (exp.currentLevelExp.toFloat() / span.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val percent = (fraction * 100f).toInt()
    val progressText = if (maxed) "MAX LEVEL" else expFormat(exp.currentLevelExp) + " / " + expFormat(span) + " EXP"
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "TOTAL EXP", color = HomeDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(
                text = expFormat(exp.totalExp),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF2A2A2A))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Color(0xFFB37700), HomeGold)))
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = progressText, color = HomeDim, fontSize = 11.sp)
            Text(text = "$percent%", color = HomeGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
