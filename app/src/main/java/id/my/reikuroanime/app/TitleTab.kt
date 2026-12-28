package id.my.reikuroanime.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Isi tab GELAR di profil: progres ke gelar berikutnya dan daftar 25 plat.
@Composable
fun TitleTab(authGate: AuthGate, level: Int, activeName: String?, isMe: Boolean, onSelected: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var titles by remember { mutableStateOf<List<TitleEntry>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }

    LaunchedEffect(retry) {
        failed = false
        try {
            titles = authGate.call { token -> TitleApi.getTitles(token) }.titles.sortedBy { it.levelMin }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
    }

    val list = titles
    if (list == null) {
        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            if (failed) Text("Gagal memuat. Coba lagi", color = BlueTheme.Cyan, modifier = Modifier.clickable { retry += 1 }.padding(12.dp))
            else CircularProgressIndicator(color = BlueTheme.Cyan)
        }
        return
    }

    // Profil sendiri memakai status dari server, profil orang lain dihitung dari levelnya.
    fun isOpen(t: TitleEntry) = if (isMe) t.unlocked else level >= t.levelMin
    val next = list.firstOrNull { !isOpen(it) && it.levelMin > level }

    val muncul = remember { Animatable(0f) }
    LaunchedEffect(Unit) { muncul.animateTo(1f, tween(350)) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).graphicsLayer { alpha = muncul.value }) {
        Text(
            if (next == null) "Semua gelar sudah terbuka" else (next.levelMin - level).toString() + " level lagi untuk gelar " + next.name,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        val from = list.lastOrNull { it.levelMin <= level }?.levelMin ?: 1
        val progress = if (next == null) 1f else ((level - from).toFloat() / (next.levelMin - from).coerceAtLeast(1)).coerceIn(0f, 1f)
        Box(Modifier.padding(top = 8.dp, bottom = 10.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(BlueTheme.Panel)) {
            Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(BlueTheme.Electric))
        }

        list.forEachIndexed { i, t ->
            val open = isOpen(t)
            val current = activeName != null && t.name.equals(activeName, ignoreCase = true)
            val canPick = isMe && open && !current && !sending
            val denyut = remember { Animatable(1f) }
            var dipilih by remember { mutableStateOf(false) }
            LaunchedEffect(current) {
                if (current && dipilih) {
                    denyut.snapTo(1.25f)
                    denyut.animateTo(1f, tween(500))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(enabled = canPick) {
                        sending = true
                        dipilih = true
                        scope.launch {
                            try {
                                authGate.call { token -> TitleApi.selectTitle(token, t.id) }
                                Toast.makeText(context, "Gelar " + t.name + " dipakai", Toast.LENGTH_SHORT).show()
                                onSelected()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Toast.makeText(context, pesanGalat(e), Toast.LENGTH_SHORT).show()
                            }
                            sending = false
                        }
                    }
                    .drawBehind {
                        // Garis penghubung antar gelar.
                        val x = 6.dp.toPx()
                        val mid = size.height / 2
                        val line = BlueTheme.Deep
                        val stroke = 2.dp.toPx()
                        drawLine(line, Offset(x, if (i == 0) mid else 0f), Offset(x, if (i == list.lastIndex) mid else size.height), stroke)
                        drawLine(line, Offset(x, mid), Offset(x + 14.dp.toPx(), mid), stroke)
                        drawCircle(if (current) BlueTheme.Cyan else line, (if (current) 5 else 3).dp.toPx(), Offset(x, mid))
                    }
                    .padding(start = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    Modifier
                        .graphicsLayer {
                            alpha = if (open) 1f else 0.35f
                            scaleX = denyut.value
                            scaleY = denyut.value
                        }
                        .then(if (current) Modifier.border(1.5.dp, BlueTheme.Cyan, RoundedCornerShape(8.dp)).padding(5.dp) else Modifier)
                ) {
                    TitlePlate(t.name, small = !current, bergerak = open)
                }
                Text(
                    text = when {
                        current -> "Gelar sekarang"
                        open -> "Terbuka"
                        else -> (t.levelMin - level).coerceAtLeast(0).toString() + " level lagi"
                    },
                    color = if (current) Color.White else BlueTheme.Soft,
                    fontSize = 13.sp,
                    fontWeight = if (current) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
