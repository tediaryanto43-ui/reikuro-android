package id.my.reikuroanime.app

import android.content.Context
import android.icu.text.BreakIterator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val dmEmojiGroups: List<Pair<String, String>> = listOf(
    "Wajah" to "😀 😃 😄 😁 😆 😅 🤣 😂 🙂 🙃 😉 😊 😇 🥰 😍 🤩 😘 😗 😚 😙 😋 😛 😜 🤪 😝 🤑 🤗 🤭 🤫 🤔 🤐 🤨 😐 😑 😶 😏 😒 🙄 😬 🤥 😌 😔 😪 🤤 😴 😷 🤒 🤕 🤢 🤮 🤧 🥵 🥶 🥴 😵 🤯 🤠 🥳 😎 🤓 🧐 😕 😟 🙁 😮 😯 😲 😳 🥺 😦 😧 😨 😰 😥 😢 😭 😱 😖 😣 😞 😓 😩 😫 😤 😡 😠 🤬 😈 👿 💀 💩 🤡 👻 👽 🤖",
    "Tangan" to "👋 🤚 ✋ 🖖 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ 👍 👎 ✊ 👊 🤛 🤜 👏 🙌 👐 🤲 🤝 🙏 ✍️ 💪 👀 👅 👄",
    "Hewan" to "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐒 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦇 🐺 🐗 🐴 🦄 🐝 🐛 🦋 🐌 🐞 🐜 🐢 🐍 🦎 🐙 🦑 🦐 🦀 🐠 🐟 🐬 🐳 🦈 🐊 🐘 🐪 🦒 🐄 🐎 🐑 🐐 🦌 🐕 🐈 🌸 🌹 🌻 🌴 🌵 🍀 🍁",
    "Makanan" to "🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍈 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🍆 🥑 🥦 🥒 🌶️ 🌽 🥕 🥔 🍠 🥐 🍞 🥖 🧀 🥚 🍳 🥞 🥓 🍗 🍖 🌭 🍔 🍟 🍕 🥪 🌮 🌯 🥗 🍝 🍜 🍲 🍛 🍣 🍱 🥟 🍤 🍙 🍚 🍘 🍥 🍡 🍧 🍨 🍦 🥧 🍰 🎂 🍮 🍭 🍬 🍫 🍿 🍩 🍪 🥛 ☕ 🍵 🥤",
    "Aktivitas" to "⚽ 🏀 🏈 ⚾ 🎾 🏐 🎱 🏓 🏸 🥅 ⛳ 🎣 🥊 🥋 🎽 🛹 🎿 🏆 🥇 🥈 🥉 🎫 🎪 🎭 🎨 🎬 🎤 🎧 🎼 🎹 🥁 🎷 🎺 🎸 🎻 🎲 🎯 🎳 🎮 🎰 🧩 🎉 🎊 🎈 🎁 🎀 🎃 🎄",
    "Perjalanan" to "🚗 🚕 🚙 🚌 🏎️ 🚓 🚑 🚒 🚚 🚛 🚜 🛵 🏍️ 🚲 🚨 🚃 🚄 🚅 🚂 🚆 🚇 🚉 ✈️ 🚀 🛸 🚁 ⛵ 🚤 🚢 ⚓ ⛽ 🚦 🗺️ 🗿 🗽 🗼 🏰 🏯 🎡 🎢 🎠 🌋 🏠 🏡 🏢 🏥 🏦 🏨 🏫 🌙 ⭐ 🌈 ☀️ ⛅ 🌧️ ⚡ ❄️ 🔥 💧 🌊",
    "Benda" to "⌚ 📱 💻 ⌨️ 🖨️ 📷 📸 📹 🎥 📞 📺 📻 ⏰ ⌛ 🔋 🔌 💡 🔦 🕯️ 💸 💵 💰 💳 💎 🔧 🔨 🔩 ⚙️ 🔫 💣 🔪 🛡️ 🔮 💊 💉 🚽 🚿 🛁 🔑 🚪 🛏️ 🎒 👓 👑 👒 🎓 📦 📫 📜 📄 📊 📅 📁 📰 📓 📕 📗 📘 📙 📚 🔖 🔗 📎 📐 📏 📌 📍 ✂️ 🖊️ 📝 ✏️ 🔍 🔒 🔓",
    "Simbol" to "❤️ 🧡 💛 💚 💙 💜 🖤 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💯 💢 💥 💫 💦 💨 💬 💭 💤 ✨ 🌟 ✅ ❌ ❓ ❗ ‼️ ⚠️ 🚫 🔞 ♻️ 🔱 🔰 ⭕ ➕ ➖ ➗ ✖️ ™️ ©️ ®️",
    "Bendera" to "🏁 🚩 🎌 🏴 🇮🇩 🇯🇵 🇰🇷 🇨🇳 🇲🇾 🇸🇬 🇹🇭 🇵🇭 🇻🇳 🇮🇳 🇸🇦 🇵🇸 🇹🇷 🇬🇧 🇺🇸 🇫🇷 🇩🇪 🇮🇹 🇪🇸 🇳🇱 🇧🇷 🇦🇷 🇦🇺"
)

// Hapus satu karakter utuh (emoji tidak terpotong).
fun dmDropLast(text: String): String {
    if (text.isEmpty()) return text
    val it = BreakIterator.getCharacterInstance()
    it.setText(text)
    it.last()
    val cut = it.previous()
    return if (cut == BreakIterator.DONE) "" else text.substring(0, cut)
}

@Composable
fun DmEmojiToggle(open: Boolean, onClick: () -> Unit) {
    Box(modifier = Modifier.size(width = 40.dp, height = 48.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val line = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
            val c = BlueTheme.Cyan
            if (open) {
                drawRoundRect(c, Offset(w * 0.03f, w * 0.2f), Size(w * 0.94f, w * 0.6f), CornerRadius(w * 0.1f), style = line)
                for (x in listOf(0.22f, 0.4f, 0.6f, 0.78f)) drawCircle(c, w * 0.045f, Offset(w * x, w * 0.39f))
                drawLine(c, Offset(w * 0.28f, w * 0.62f), Offset(w * 0.72f, w * 0.62f), 1.8.dp.toPx(), StrokeCap.Round)
            } else {
                drawCircle(c, w * 0.45f, style = line)
                drawCircle(c, w * 0.06f, Offset(w * 0.35f, w * 0.4f))
                drawCircle(c, w * 0.06f, Offset(w * 0.65f, w * 0.4f))
                drawArc(c, 25f, 130f, false, Offset(w * 0.27f, w * 0.27f), Size(w * 0.46f, w * 0.46f), style = line)
            }
        }
    }
}

@Composable
fun DmEmojiPanel(onPick: (String) -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("dm_emoji", Context.MODE_PRIVATE) }
    // Daftar Terbaru dibaca sekali saat dibuka supaya posisi emoji tidak bergeser saat diketuk.
    val recent = remember { store.getString("recent", "").orEmpty().split(" ").filter { it.isNotEmpty() } }
    var tab by remember { mutableIntStateOf(if (recent.isEmpty()) 1 else 0) }
    val shown = remember(tab) { if (tab == 0) recent else dmEmojiGroups[tab - 1].second.split(" ") }
    Column(modifier = Modifier.fillMaxWidth().height(300.dp).background(BlueTheme.BgAlt)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("Terbaru") + dmEmojiGroups.map { it.first }).forEachIndexed { i, name ->
                    Text(name, color = if (tab == i) BlueTheme.Cyan else BlueTheme.Soft, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (tab == i) BlueTheme.Deep else BlueTheme.BgAlt)
                            .clickable { tab = i }.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onDelete() }, contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val w = size.width
                    val line = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(w * 0.32f, w * 0.22f)
                        lineTo(w * 0.95f, w * 0.22f)
                        lineTo(w * 0.95f, w * 0.78f)
                        lineTo(w * 0.32f, w * 0.78f)
                        lineTo(w * 0.04f, w * 0.5f)
                        close()
                    }
                    drawPath(p, BlueTheme.Ice, style = line)
                    drawLine(BlueTheme.Ice, Offset(w * 0.5f, w * 0.38f), Offset(w * 0.74f, w * 0.62f), 1.8.dp.toPx(), StrokeCap.Round)
                    drawLine(BlueTheme.Ice, Offset(w * 0.74f, w * 0.38f), Offset(w * 0.5f, w * 0.62f), 1.8.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        if (shown.isEmpty()) {
            Text("Belum ada emoji terbaru.", color = BlueTheme.Soft, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(8), modifier = Modifier.fillMaxSize()) {
                items(shown) { e ->
                    Box(modifier = Modifier.height(44.dp).clickable {
                        onPick(e)
                        val old = store.getString("recent", "").orEmpty().split(" ").filter { it.isNotEmpty() && it != e }
                        store.edit().putString("recent", (listOf(e) + old).take(24).joinToString(" ")).apply()
                    }, contentAlignment = Alignment.Center) { Text(e, fontSize = 24.sp) }
                }
            }
        }
    }
}
