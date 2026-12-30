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
import java.util.Locale
import kotlinx.coroutines.CancellationException

private val LibBg = BlueTheme.Bg
private val LibGold = BlueTheme.Electric
private val LibSoft = BlueTheme.Soft
private val LibLine = BlueTheme.Deep
private val LibBlue = Color(0xFF2563EB)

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
private fun LibCard(entry: BookmarkEntry, modifier: Modifier, onOpen: (String) -> Unit) {
    val eps = if (entry.airing) entry.latestEpisode else (entry.totalEpisodes ?: entry.latestEpisode)
    val rating = entry.rating
    val labelColor = if (entry.airing) LibBlue else LibGold
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(14.dp))
            .background(LibLine)
            .clickable { onOpen(entry.slug) }
    ) {
        RemoteImage(entry.posterUrl, Modifier.fillMaxSize())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x66000000), Color.Transparent, Color(0xCC000000))
                    )
                )
        )
        if (eps != null) {
            Text(
                text = "Eps " + eps,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 8.dp)
            )
        }
        if (rating != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LibStar(LibGold, 11.dp)
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = String.format(Locale.US, "%.2f", rating),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(labelColor)
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (entry.airing) "Ongoing" else "Tamat",
                color = if (entry.airing) Color.White else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LibTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) LibGold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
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
            text = "Perpustakaan",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(CircleShape)
                .border(1.5.dp, LibGold, CircleShape)
                .padding(4.dp)
        ) {
            LibTab("Semua", tab == 0, Modifier.weight(1f)) { tab = 0 }
            LibTab("Tamat", tab == 1, Modifier.weight(1f)) { tab = 1 }
            LibTab("Ongoing", tab == 2, Modifier.weight(1f)) { tab = 2 }
        }
        Spacer(modifier = Modifier.height(14.dp))
        val list = items
        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; reload += 1 }) {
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
                            containerColor = LibGold,
                            contentColor = Color.White
                        )
                    ) { Text("Coba lagi") }
                }
            }
            list == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LibGold)
                }
            }
            else -> {
                val shown = when (tab) {
                    1 -> list.filter { !it.airing }
                    2 -> list.filter { it.airing }
                    else -> list
                }
                if (shown.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
                        Text(
                            text = "Belum ada anime di perpustakaan.",
                            color = LibSoft,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 40.dp)
                        )
                    }
                } else {
                    LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 130.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(shown.chunked(3)) { row ->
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
