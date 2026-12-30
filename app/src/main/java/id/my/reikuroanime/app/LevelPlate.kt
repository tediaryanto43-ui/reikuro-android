package id.my.reikuroanime.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private val LvNavyTop = Color(0xF00A2E63)
private val LvNavyBottom = Color(0xF0071B38)
private val LvCyan = Color(0xFF00D9FF)

// Plat level: satu desain untuk semua level.
@Composable
fun LevelPlate(level: Any?, modifier: Modifier = Modifier, small: Boolean = false) {
    val digits = (level?.toString() ?: "1").filter { it.isDigit() }.ifEmpty { "1" }

    // Ukuran huruf dihitung dari dp supaya tidak keluar dari plat saat font HP diperbesar.
    val textSize = with(LocalDensity.current) { (if (small) 12.dp else 13.dp).toSp() }
    val label = buildAnnotatedString {
        withStyle(SpanStyle(color = LvCyan)) { append("Lv. ") }
        append(digits)
    }

    Box(
        modifier = modifier
            .padding(horizontal = if (small) 6.dp else 8.dp, vertical = if (small) 4.dp else 10.dp)
            .height(if (small) 22.dp else 26.dp)
            .widthIn(min = if (small) 48.dp else 56.dp)
            .clearAndSetSemantics { contentDescription = "Lv " + digits }
            .drawBehind {
                val radius = (if (small) 7.dp else 8.dp).toPx()

                // Cahaya lembut di luar border.
                for (i in 1..3) {
                    val g = i * 1.dp.toPx()
                    drawRoundRect(
                        color = LvCyan.copy(alpha = 0.16f / i),
                        topLeft = Offset(-g, -g),
                        size = Size(size.width + 2 * g, size.height + 2 * g),
                        cornerRadius = CornerRadius(radius + g),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Badan navy.
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(LvNavyTop, LvNavyBottom)),
                    cornerRadius = CornerRadius(radius)
                )

                // Sedikit efek kaca di setengah bagian atas.
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                        endY = size.height * 0.5f
                    ),
                    size = Size(size.width, size.height * 0.5f),
                    cornerRadius = CornerRadius(radius)
                )

                // Border tipis.
                drawRoundRect(
                    color = LvCyan.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(radius),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .padding(horizontal = if (small) 8.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                color = Color.White,
                fontSize = textSize,
                lineHeight = textSize,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            )
        )
    }
}
