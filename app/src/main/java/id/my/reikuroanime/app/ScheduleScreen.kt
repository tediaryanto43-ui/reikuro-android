package id.my.reikuroanime.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException

private val SchBg = BlueTheme.Bg
private val SchGold = Color(0xFF00D9FF)
private val SchInk = Color(0xFF050B16)
private val SchText = BlueTheme.Ice
private val SchGlass = Brush.verticalGradient(listOf(Color(0xCC0A2E63), Color(0xCC071B38)))
private val SchCard = BlueTheme.Panel
private val SchSoft = BlueTheme.Soft
private val SchLine = BlueTheme.Deep
private val SchGreen = Color(0xFF22C55E)
private val SchRed = Color(0xFFDC3545)

private class SchDay(val iso: Int, val dom: Int, val label: String)

private val SchNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

private fun schWib(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))

private fun schDays(): List<SchDay> {
    val base = schWib()
    return (0 until 7).map { i ->
        val c = base.clone() as Calendar
        c.add(Calendar.DAY_OF_MONTH, i)
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val iso = if (dow == Calendar.SUNDAY) 7 else dow - 1
        SchDay(iso, c.get(Calendar.DAY_OF_MONTH), SchNames[iso - 1])
    }
}

private fun schMinutes(hhmm: String): Int? {
    val p = hhmm.split(":")
    if (p.size != 2) return null
    val h = p[0].toIntOrNull() ?: return null
    val m = p[1].toIntOrNull() ?: return null
    return h * 60 + m
}

private fun schShowTime(airTime: String, delay: Int): String {
    val base = schMinutes(airTime) ?: return ""
    val total = (base + delay) % 1440
    return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
}

@Composable
private fun SchClock(color: Color, iconSize: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val c = Offset(w / 2f, size.height / 2f)
        val sw = w * 0.11f
        drawCircle(color = color, radius = w / 2f - sw, center = c, style = Stroke(width = sw))
        drawLine(color, c, Offset(c.x, c.y - w * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, c, Offset(c.x + w * 0.2f, c.y), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun SchPlusMinus(color: Color, iconSize: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.16f
        val cx = w / 2f
        val arm = w * 0.32f
        val py = h * 0.36f
        drawLine(color, Offset(cx - arm, py), Offset(cx + arm, py), strokeWidth = sw, cap = StrokeCap.Butt)
        drawLine(color, Offset(cx, py - arm), Offset(cx, py + arm), strokeWidth = sw, cap = StrokeCap.Butt)
        drawLine(color, Offset(cx - arm, h * 0.9f), Offset(cx + arm, h * 0.9f), strokeWidth = sw, cap = StrokeCap.Butt)
    }
}

@Composable
private fun SchDayChip(day: SchDay, count: Int, selected: Boolean, today: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(33.dp)
    val src = remember { MutableInteractionSource() }
    var m = Modifier
        .width(66.dp)
        .bluePress(src)
        .clip(shape)
    if (!selected) {
        m = m.background(SchCard.copy(alpha = 0.55f)).border(if (today) 1.5.dp else 1.dp, if (today) SchGold else SchLine, shape)
    }
    val ink = if (selected) SchInk else SchText
    Column(
        modifier = m.clickable(src, LocalIndication.current, onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(day.label, color = if (selected) ink else SchGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(day.dom.toString(), color = ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(modifier = Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            if (today) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) Color(0x33050B16) else Color(0x3300D9FF))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Hari ini", color = if (selected) ink else SchGold, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            } else {
                Text(
                    text = count.toString() + " anime",
                    color = if (selected) ink else SchSoft,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SchRow(entry: ScheduleEntry, aired: Boolean, onOpen: (String) -> Unit) {
    val badgeColor = if (aired) SchGreen else SchRed
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 12.dp, end = 16.dp)
    ) {
        Column(modifier = Modifier.width(54.dp).padding(top = 12.dp)) {
            Text(entry.airTime, color = SchGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("WIB", color = SchGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Canvas(modifier = Modifier.width(20.dp).fillMaxHeight()) {
            val x = size.width / 2f
            drawLine(SchGold, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3f)
            drawCircle(SchGold, radius = 6.dp.toPx(), center = Offset(x, 22.dp.toPx()))
        }
        Box(modifier = Modifier.weight(1f).padding(start = 6.dp, bottom = 14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .bluePress(src)
                    .shadow(if (LiteMode.on) 0.dp else 4.dp, RoundedCornerShape(14.dp), ambientColor = SchGold, spotColor = SchGold)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SchInk)
                    .background(SchGlass)
                    .border(1.dp, SchLine, RoundedCornerShape(14.dp))
                    .clickable(src, LocalIndication.current) { onOpen(entry.slug) }
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(66.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SchLine)
                ) {
                    RemoteImage(entry.posterUrl, Modifier.fillMaxSize())
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(badgeColor))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (aired) "Sudah tayang" else "Belum tayang",
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = entry.title,
                        color = SchText,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val delay = entry.delayMinutes
                    if (delay != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0x2200D9FF))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SchClock(SchGold, 13.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            SchPlusMinus(SchGold, 16.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = schShowTime(entry.airTime, delay),
                                color = SchGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleScreen(onOpenAnime: (String) -> Unit) {
    var items by remember { mutableStateOf<List<ScheduleEntry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(0) }

    var refreshing by remember { mutableStateOf(false) }
    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(reload) {
        if (items == null) error = null
        try {
            items = AnimeApi.getSchedules()
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (items == null) error = pesanGalat(e) else toastGalat(refreshCtx, pesanGalat(e))
        }
        refreshing = false
    }

    val days = remember { schDays() }
    val pos by animateFloatAsState(selected.toFloat(), tween(if (LiteMode.on) 0 else 250), label = "hari")
    val fade = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (!LiteMode.on) {
            fade.snapTo(0.2f)
            fade.animateTo(1f, tween(220))
        }
    }
    val now = schWib()
    val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

    Column(modifier = Modifier.fillMaxSize().background(SchBg).statusBarsPadding()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color(0x660A2E63), Color.Transparent)))
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(20.dp)) {
                val w = size.width
                val sw = w * 0.09f
                drawRoundRect(SchGold, Offset(sw, w * 0.16f), Size(w - sw * 2, w * 0.76f), CornerRadius(w * 0.16f), style = Stroke(sw))
                drawLine(SchGold, Offset(sw, w * 0.4f), Offset(w - sw, w * 0.4f), sw)
                drawLine(SchGold, Offset(w * 0.32f, w * 0.06f), Offset(w * 0.32f, w * 0.24f), sw, StrokeCap.Round)
                drawLine(SchGold, Offset(w * 0.68f, w * 0.06f), Offset(w * 0.68f, w * 0.24f), sw, StrokeCap.Round)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "JADWAL ANIME", color = SchText, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        val list = items
        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; reload += 1 }) {
when {
            error != null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error ?: "", color = SchSoft, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { reload += 1 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SchGold,
                            contentColor = SchInk
                        )
                    ) { Text("Coba lagi") }
                }
            }
            list == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SchGold)
                }
            }
            else -> {
                val day = days[selected.coerceIn(0, 6)]
                val shown = list
                    .filter { it.dayOfWeek == day.iso }
                    .sortedWith(compareBy({ it.airTime }, { it.title }))
                LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 130.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .drawBehind {
                                    val w = 66.dp.toPx()
                                    val x = pos * (w + 8.dp.toPx())
                                    val r = CornerRadius(w / 2f)
                                    if (!LiteMode.on) {
                                        val g = 3.dp.toPx()
                                        drawRoundRect(SchGold.copy(alpha = 0.2f), Offset(x - g, -g), Size(w + g * 2, size.height + g * 2), CornerRadius(w / 2f + g))
                                    }
                                    drawRoundRect(SchGold, Offset(x, 0f), Size(w, size.height), r)
                                },
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            days.forEachIndexed { i, d ->
                                SchDayChip(
                                    day = d,
                                    count = list.count { it.dayOfWeek == d.iso },
                                    selected = i == selected,
                                    today = i == 0,
                                    onClick = { selected = i }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(SchLine))
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    if (shown.isEmpty()) {
                        item {
                            Text(
                                text = "Belum ada jadwal di hari ini.",
                                color = SchSoft,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 40.dp)
                            )
                        }
                    } else {
                        items(shown) { entry ->
                            val t = schMinutes(entry.airTime)
                            val aired = selected == 0 && t != null && nowMin >= t
                            Box(modifier = Modifier.graphicsLayer { alpha = fade.value }) { SchRow(entry, aired, onOpenAnime) }
                        }
                    }
                }
            }
        }
}
    }
}
