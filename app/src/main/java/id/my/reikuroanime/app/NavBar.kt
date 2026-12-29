package id.my.reikuroanime.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

private val NavGlass = Color(0xFF071B38)
private val NavCyan = Color(0xFF00D9FF)
private val NavIdle = Color(0xFF5F7391)

// Navbar kaca biru melayang dengan satu kapsul aktif yang meluncur dan meregang.
@Composable
internal fun HomeBottomBar(selected: Int, onSelect: (Int) -> Unit, haze: HazeState) {
    val lite = LiteMode.on
    val move = updateTransition(selected, label = "nav")
    // Tepi depan lebih cepat dari tepi belakang: itu yang membuat efek meregang.
    val left = move.animateFloat(
        transitionSpec = { tween(if (lite || targetState < initialState) 200 else 320) },
        label = "navKiri"
    ) { it.toFloat() }
    val right = move.animateFloat(
        transitionSpec = { tween(if (lite || targetState > initialState) 200 else 320) },
        label = "navKanan"
    ) { it.toFloat() }
    val shape = RoundedCornerShape(32.dp)
    val glass = if (lite) Modifier.background(NavGlass) else Modifier.hazeEffect(haze) {
        backgroundColor = BlueTheme.Bg
        blurRadius = 18.dp
        tints = listOf(HazeTint(NavGlass.copy(alpha = 0.68f)))
        noiseFactor = 0f
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Bayangan lembut hanya di luar kaca.
                    for (i in 1..4) {
                        val d = i * 1.5.dp.toPx()
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.16f / i),
                            topLeft = Offset(-d, -d + 3.dp.toPx()),
                            size = Size(size.width + 2 * d, size.height + 2 * d),
                            cornerRadius = CornerRadius(32.dp.toPx() + d),
                            style = Stroke(1.5.dp.toPx())
                        )
                    }
                }
                .clip(shape)
                .then(glass)
                .background(Brush.verticalGradient(listOf(Color(0x2640B4FF), Color.Transparent)))
                .border(1.dp, Color(0x4D3FA9FF), shape)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .drawBehind {
                        val slot = size.width / 5f
                        val w = minOf(56.dp.toPx(), slot)
                        val x = left.value * slot + (slot - w) / 2f
                        val x2 = right.value * slot + (slot + w) / 2f
                        val top = 3.dp.toPx()
                        val h = size.height - 2 * top
                        val box = Size(x2 - x, h)
                        val round = CornerRadius(h / 2f)
                        if (!lite) for (i in 1..3) {
                            val d = i * 1.5.dp.toPx()
                            drawRoundRect(
                                NavCyan.copy(alpha = 0.14f / i),
                                topLeft = Offset(x - d, top - d),
                                size = Size(box.width + 2 * d, h + 2 * d),
                                cornerRadius = CornerRadius(h / 2f + d),
                                style = Stroke(1.5.dp.toPx())
                            )
                        }
                        drawRoundRect(NavCyan.copy(alpha = 0.16f), Offset(x, top), box, round)
                        drawRoundRect(
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                                startY = top, endY = top + h * 0.6f
                            ),
                            Offset(x, top), box, round
                        )
                        drawRoundRect(
                            NavCyan.copy(alpha = 0.45f), Offset(x, top), box, round,
                            style = Stroke(1.dp.toPx())
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(5) { index ->
                    val source = remember { MutableInteractionSource() }
                    val pressed by source.collectIsPressedAsState()
                    val scale = animateFloatAsState(if (pressed) 0.88f else 1f, tween(120), label = "tekan")
                    val color by animateColorAsState(
                        if (index == selected) NavCyan else NavIdle, tween(220), label = "warna"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(interactionSource = source, indication = null) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }) {
                            NavIcon(index, color)
                        }
                    }
                }
            }
        }
    }
}
