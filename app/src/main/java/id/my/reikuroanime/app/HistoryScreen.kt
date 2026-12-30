package id.my.reikuroanime.app

import androidx.compose.foundation.verticalScroll

import androidx.compose.foundation.rememberScrollState

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.cancellation.CancellationException

private val HisBg = BlueTheme.Bg
private val HisGold = BlueTheme.Electric
private val HisBox = BlueTheme.Panel
private val HisSoft = BlueTheme.Soft
private val MONTHS = listOf(
    "JAN", "FEB", "MAR", "APR", "MEI", "JUN",
    "JUL", "AGU", "SEP", "OKT", "NOV", "DES"
)

// "2026-12-22T07:24:28.720Z" menjadi "22 DES 26" (WIB).
private fun dateLabel(iso: String): String {
    val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    parser.timeZone = TimeZone.getTimeZone("UTC")
    val date = runCatching { parser.parse(iso.take(19)) }.getOrNull() ?: return "-"
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"), Locale.US)
    cal.time = date
    val year = (cal.get(Calendar.YEAR) % 100).toString().padStart(2, '0')
    return "${cal.get(Calendar.DAY_OF_MONTH)} ${MONTHS[cal.get(Calendar.MONTH)]} $year"
}

private fun clock(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = (seconds % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s"
    else "${m.toString().padStart(2, '0')}:$s"
}

@Composable
fun HistoryScreen(authGate: AuthGate, onOpenAnime: (String) -> Unit, onBack: () -> Unit) {
    var items by remember { mutableStateOf<List<WatchItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var request by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var done by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    var refreshing by remember { mutableStateOf(false) }
    val refreshCtx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(request) {
        loading = true
        val target = if (refreshing) 1 else page
        error = null
        try {
            val result = authGate.call { token -> AnimeApi.getHistory(token, target) }
            items = if (target == 1) result.items else (items + result.items).distinctBy { it.episode.id }
            done = result.items.isEmpty() || target * result.limit >= result.total
            page = target + 1
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (refreshing && items.isNotEmpty()) toastGalat(refreshCtx, pesanGalat(e)) else error = pesanGalat(e)
        }
        loading = false
        refreshing = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HisBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val w = 2.5.dp.toPx()
                    val mid = Offset(0f, size.height / 2)
                    drawLine(Color.White, mid, Offset(size.width, mid.y), w, StrokeCap.Round)
                    drawLine(Color.White, mid, Offset(size.width * 0.35f, size.height * 0.2f), w, StrokeCap.Round)
                    drawLine(Color.White, mid, Offset(size.width * 0.35f, size.height * 0.8f), w, StrokeCap.Round)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Riwayat Tonton", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }

        RefreshBox(refreshing = refreshing, onRefresh = { refreshing = true; request += 1 }) {
if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val message = error
                when {
                    loading -> CircularProgressIndicator(color = HisGold)
                    message != null -> {
                        Text(message, color = HisSoft, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { request += 1 }) { Text("Coba lagi") }
                    }
                    else -> Text("Belum ada riwayat tonton.", color = HisSoft, fontSize = 14.sp)
                }
            }
        } else {
            LazyColumn(overscrollEffect = rememberElasticOverscroll(), 
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.groupBy { dateLabel(it.watchedAt) }.forEach { (date, list) ->
                    item(key = "d-$date") { DateHeader(date) }
                    items(list, key = { it.episode.id }) { entry ->
                        HistoryCard(entry) { onOpenAnime(entry.anime.slug) }
                    }
                }
                if (!done) {
                    item(key = "more") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (error != null) {
                                Button(onClick = { request += 1 }) { Text("Coba lagi") }
                            } else {
                                CircularProgressIndicator(color = HisGold)
                                LaunchedEffect(page, loading) { if (!loading) request += 1 }
                            }
                        }
                    }
                }
            }
        }
}
    }
}

@Composable
private fun DateHeader(date: String) {
    Row(
        modifier = Modifier.padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(4.dp).height(20.dp).background(HisGold))
        Spacer(modifier = Modifier.width(8.dp))
        Text(date, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun HistoryCard(entry: WatchItem, onClick: () -> Unit) {
    val duration = entry.durationSeconds ?: 0
    val fraction = if (duration > 0) {
        (entry.progressSeconds.toFloat() / duration).coerceIn(0f, 1f)
    } else {
        0f
    }
    Row(modifier = Modifier.fillMaxWidth().height(120.dp).clickable(onClick = onClick)) {
        RemoteImage(
            entry.anime.posterUrl,
            Modifier.width(80.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                entry.anime.title,
                color = HisGold,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(HisBox)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text("Eps ${entry.episode.number}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    val time = if (duration > 0) {
                        "${clock(entry.progressSeconds)} / ${clock(duration)}"
                    } else {
                        clock(entry.progressSeconds)
                    }
                    Text(time, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BlueTheme.Deep)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(fraction).fillMaxHeight().background(HisGold))
                }
            }
        }
    }
}
