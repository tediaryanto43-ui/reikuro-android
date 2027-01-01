package id.my.reikuroanime.app

import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import java.util.Locale
import kotlinx.coroutines.CancellationException

private val LibBg = Color(0xFF050B16)
private val LibPanel = Color(0xFF0A2E63)
private val LibCyan = Color(0xFF00D9FF)
private val LibIce = Color(0xFFB9E5FF)
private val LibSoft = Color(0xFF9AAAC0)
private val LibGold = Color(0xFFFACC15)
private val LibBlue = Color(0xFF087BFF)

@Composable
private fun LibStar(color: Color, iconSize: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val cx = size.width / 2f
        val cy = size.height * 0.53f
        val r = size.width / 2f
        val p = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val ang = -Math.PI / 2.0 + i * Math.PI / 5.0
            val x = cx + (rad * Math.cos(ang)).toFloat()
            val y = cy + (rad * Math.sin(ang)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        drawPath(p, color)
    }
}

@Composable
private fun LibBadge(modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xB3050B16))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

@Composable
private fun LibCard(entry: BookmarkEntry, modifier: Modifier, onOpen: (String) -> Unit) {
    val eps = if (entry.airing) entry.latestEpisode else (entry.totalEpisodes ?: entry.latestEpisode)
    val rating = entry.rating
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(LibPanel.copy(alpha = 0.55f))
            .border(1.dp, LibIce.copy(alpha = 0.14f), shape)
            .clickable { onOpen(entry.slug) }
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(shape).background(LibPanel)) {
            RemoteImage(entry.posterUrl, Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0x66050B16), Color.Transparent, Color(0xD9050B16)))
                )
            )
            if (eps != null) {
                LibBadge(Modifier.align(Alignment.TopStart).padding(5.dp)) {
                    Text("Eps " + eps, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            if (rating != null) {
                LibBadge(Modifier.align(Alignment.TopEnd).padding(5.dp)) {
                    LibStar(BlueTheme.Gold, 10.dp)
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(String.format(Locale.US, "%.2f", rating), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (entry.airing) LibBlue else LibPanel)
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (entry.airing) "Ongoing" else "Tamat", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        Text(
            text = entry.title.orEmpty(),
            color = LibIce,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LibTabs(tab: Int, onSelect: (Int) -> Unit) {
    val position by animateFloatAsState(
        targetValue = tab.toFloat(),
        animationSpec = if (LiteMode.on) snap() else tween(220),
        label = "libTab"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(CircleShape)
            .background(LibPanel.copy(alpha = 0.55f))
            .border(1.dp, LibIce.copy(alpha = 0.18f), CircleShape)
            .padding(4.dp)
            .drawBehind {
                val w = size.width / 3f
                val start = Offset(position * w, 0f)
                val box = Size(w, size.height)
                val corner = CornerRadius(size.height / 2f)
                drawRoundRect(LibCyan.copy(alpha = 0.22f), start, box, corner)
                drawRoundRect(LibCyan, start, box, corner, style = Stroke(1.dp.toPx()))
            }
    ) {
        listOf("Semua", "Tamat", "Sedang Tayang").forEachIndexed { index, label ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (index == tab) Color.White else LibSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LibEmpty(tab: Int) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 48.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(44.dp)) {
            val p = Path()
            p.moveTo(size.width * 0.22f, size.height * 0.08f)
            p.lineTo(size.width * 0.78f, size.height * 0.08f)
            p.lineTo(size.width * 0.78f, size.height * 0.92f)
            p.lineTo(size.width * 0.5f, size.height * 0.68f)
            p.lineTo(size.width * 0.22f, size.height * 0.92f)
            p.close()
            drawPath(p, LibCyan, style = Stroke(2.dp.toPx()))
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when (tab) {
                1 -> "Belum ada anime tamat di Library."
                2 -> "Belum ada anime yang sedang tayang di Library."
                else -> "Belum ada anime di Library."
            },
            color = LibSoft,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LibraryScreen(authGate: AuthGate, onOpenAnime: (String) -> Unit) {
    var items by remember { mutableStateOf<List<BookmarkEntry>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    var refreshing by remember { mutableStateOf(false) }
    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(reload) {
        if (items == null) error = null
        try {
            items = authGate.call { token -> AnimeApi.getBookmarks(token) }
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (items == null) error = pesanGalat(e) else toastGalat(refreshCtx, pesanGalat(e))
        }
        refreshing = false
    }

    Column(modifier = Modifier.fillMaxSize().background(LibBg).statusBarsPadding()) {
        Text(
            text = "Library",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
        )
        LibTabs(tab) { tab = it }
        Spacer(modifier = Modifier.height(14.dp))
        val list = items
        val fade = remember { Animatable(1f) }
        LaunchedEffect(tab) {
            if (!LiteMode.on) {
                fade.snapTo(0f)
                fade.animateTo(1f, tween(220))
            } else {
                fade.snapTo(1f)
            }
        }
        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; reload += 1 }) {
Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }) {
when {
            error != null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error ?: "", color = LibSoft, fontSize = 14.sp, textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { reload += 1 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LibBlue,
                            contentColor = Color.White
                        )
                    ) { Text("Coba lagi") }
                }
            }
            list == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LibCyan)
                }
            }
            else -> {
                val shown = when (tab) {
                    1 -> list.filter { !it.airing }
                    2 -> list.filter { it.airing }
                    else -> list
                }
                if (shown.isEmpty()) {
                    LibEmpty(tab)
                } else {
                    LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 112.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shown.chunked(3), key = { it.first().slug }) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { entry ->
                                    LibCard(entry, Modifier.weight(1f), onOpenAnime)
                                }
                                repeat(3 - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
}
}
    }
}
