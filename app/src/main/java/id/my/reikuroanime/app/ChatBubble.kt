package id.my.reikuroanime.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun BubbleTag(text: String, color: Color = BlueTheme.Deep) {
    Text(text, color = Color.White, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(color).padding(horizontal = 6.dp, vertical = 2.dp))
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChatBubble(
    m: ChatMessage, mine: Boolean, grouped: Boolean, pinned: Boolean, fresh: Boolean, selected: Boolean,
    modifier: Modifier, onReply: () -> Unit, onQuote: (Long) -> Unit, onLong: () -> Unit, onTap: () -> Unit,
    onReactions: () -> Unit,
    claiming: Boolean = false, onClaim: () -> Unit = {}, onClaimers: () -> Unit = {},
    onProfile: () -> Unit = {},
) {
    var drag by remember(m.id) { mutableFloatStateOf(0f) }
    val shift by animateFloatAsState(drag, label = "geser")
    val reply by rememberUpdatedState(onReply)
    val canReply by rememberUpdatedState(!m.deleted)
    val appear = remember(m.id) { Animatable(if (fresh) 0f else 1f) }
    LaunchedEffect(m.id) { appear.animateTo(1f) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, label = "tekan")
    val announce = m.kind == "announcement"
    val maxWidth = (LocalConfiguration.current.screenWidthDp * if (announce) 0.9f else 0.80f).dp
    val minWidth = (LocalConfiguration.current.screenWidthDp * 0.62f).dp
    val shape = RoundedCornerShape(18.dp)
    val fill = when {
        selected -> listOf(BlueTheme.Electric, BlueTheme.Electric)
        announce -> listOf(BlueTheme.Deep, BlueTheme.Royal.copy(alpha = 0.7f))
        mine -> listOf(BlueTheme.Royal, BlueTheme.Electric.copy(alpha = 0.85f))
        else -> listOf(BlueTheme.Panel.copy(alpha = 0.92f), BlueTheme.BgAlt.copy(alpha = 0.85f))
    }
    val edge = if (pinned || announce) BlueTheme.Cyan else BlueTheme.Electric.copy(alpha = 0.35f)

    Box(
        modifier.fillMaxWidth().padding(top = if (grouped) 4.dp else 7.dp)
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 24.dp.toPx()
            }
            .pointerInput(m.id) {
                val max = 80.dp.toPx()
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (drag >= max * 0.7f && canReply) reply()
                        drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                ) { change, amount ->
                    change.consume()
                    drag = (drag + amount).coerceIn(0f, max)
                }
            },
    ) {
        if (shift > 8f) Text("↩", color = BlueTheme.Cyan, fontSize = 20.sp, modifier = Modifier.align(Alignment.CenterStart))
        Row(
            Modifier.fillMaxWidth().graphicsLayer { translationX = shift },
            horizontalArrangement = if (announce) Arrangement.Center else if (mine) Arrangement.End else Arrangement.Start,
        ) {
            if (!mine && !announce) {
                ChatAvatar(m.author, onProfile)
                Spacer(Modifier.width(7.dp))
            }
            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                Column(
                    Modifier.widthIn(min = minWidth, max = maxWidth).width(IntrinsicSize.Max)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(shape).background(Brush.linearGradient(fill))
                        .border(if (pinned) 2.dp else 1.dp, edge, shape)
                        .combinedClickable(interactionSource = source, indication = null, onClick = onTap,
                            onLongClick = { if (!m.deleted) onLong() })
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    if (announce) Text("📢 Pengumuman", color = BlueTheme.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (pinned) Text("📌 Disematkan", color = BlueTheme.Cyan, fontSize = 10.sp)
                    Row(
                        Modifier.padding(vertical = 3.dp).height(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Nama dipotong lebih dulu kalau sempit, plat tetap utuh.
                        Box(Modifier.weight(1f, fill = false).clickable(onClick = onProfile)) {
                            val nama = if (mine) "Kamu" else m.author.displayName
                            if (m.author.decoName != null) NameText(m.author.decoName, nama, 13.sp)
                            else Text(nama, color = if (mine) Color.White else BlueTheme.Cyan, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        if (m.author.premium) Text("★", color = Color(0xFFFFC94D), fontSize = 12.sp,
                            modifier = Modifier.padding(start = 3.dp))
                        LevelPlate(m.author.level, Modifier.height(24.dp).wrapContentHeight(unbounded = true), small = true)
                        if (m.author.developer) DeveloperPlate(small = true)
                        else m.author.titleName?.let { TitlePlate(it, small = true, penuh = true, bergerak = !LiteMode.on) }
                    }
                    if (!m.deleted) m.reply?.let { q ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(8.dp))
                                .background(BlueTheme.Bg.copy(alpha = 0.45f))
                                .clickable { q.id?.let(onQuote) }.height(IntrinsicSize.Min),
                        ) {
                            Box(Modifier.width(3.dp).fillMaxHeight().background(BlueTheme.Cyan))
                            Column(Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                q.name?.let { Text(it, color = BlueTheme.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                Text(q.body, color = BlueTheme.Ice, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (m.deleted) Text("🚫 Pesan dihapus moderator", color = BlueTheme.Soft, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                    else if (m.voice != null) ChatVoiceBubble(m.id, m.voice)
                    else Text(m.body, color = Color.White, fontSize = 15.sp, lineHeight = 20.sp)
                    if (!m.deleted) m.giveaway?.let { ChatGiveawayCard(it, mine, m.myClaim, claiming, onClaim, onClaimers) }
                    Text(chatTime(m.createdAt), color = BlueTheme.Ice.copy(alpha = 0.7f), fontSize = 9.sp,
                        modifier = Modifier.align(Alignment.End))
                }
                ChatReactions(m) { onReactions() }
            }
            if (mine && !announce) {
                Spacer(Modifier.width(7.dp))
                ChatAvatar(m.author, onProfile)
            }
        }
    }
}

// Lebar tetap 40.dp supaya bubble sejajar, dengan atau tanpa border.
@Composable
private fun ChatAvatar(a: ChatAuthor, onClick: () -> Unit) {
    Box(Modifier.width(40.dp).clickable(onClick = onClick), contentAlignment = Alignment.TopCenter) {
        val border = a.decoBorder
        if (border != null) DecorAvatar(border, a.avatarUrl, 29.dp, a.displayName, BlueTheme.Panel)
        else RemoteImage(a.avatarUrl, Modifier.size(32.dp).clip(CircleShape))
    }
}
