package id.my.reikuroanime.app

import androidx.compose.foundation.layout.aspectRatio
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val EpNameRule = Regex("^[A-Za-z0-9 ]{2,16}$")
private val EpUserRule = Regex("^[a-z0-9._]{3,20}$")

@Composable
fun EditProfileScreen(
    authGate: AuthGate,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var profile by remember { mutableStateOf<EditProfile?>(null) }
    var failed by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var hideOnline by remember { mutableStateOf(false) }
    var showEmail by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf("") }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun fill(p: EditProfile) {
        profile = p
        name = p.displayName ?: ""
        username = p.username ?: ""
        bio = p.bio ?: ""
        hideOnline = p.hideOnline
    }

    val dirty = profile?.let {
        name != (it.displayName ?: "") || username != (it.username ?: "") ||
            bio != (it.bio ?: "") || hideOnline != it.hideOnline
    } ?: false
    var askLeave by remember { mutableStateOf(false) }
    fun leave() {
        if (dirty) askLeave = true else onBack()
    }

    BackHandler { leave() }

    LaunchedEffect(reloadKey) {
        failed = ""
        try {
            fill(authGate.call { token -> EditProfileApi.get(token) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = pesanGalat(e)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && !busy) {
            busy = true
            scope.launch {
                try {
                    val jpeg = EditProfileApi.shrinkPhoto(context, uri)
                    if (jpeg == null) {
                        toast("Foto tidak bisa dibaca.")
                    } else {
                        profile = authGate.call { token -> EditProfileApi.uploadAvatar(token, jpeg) }
                        onChanged()
                        toast("Foto diganti")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    toast(pesanGalat(e))
                }
                busy = false
            }
        }
    }

    fun save() {
        val old = profile ?: return
        if (busy) return
        if (name.isBlank()) {
            toast("Kolom nama wajib di isi")
            return
        }
        if (name.length > 16) {
            toast("Nama maksimal 16 karakter. Pendekkan dulu.")
            return
        }
        val changes = EditProfilePatch(
            displayName = name.takeIf { it != (old.displayName ?: "") },
            username = username.takeIf { it != (old.username ?: "") },
            bio = bio.takeIf { it != (old.bio ?: "") },
            hideOnline = hideOnline.takeIf { it != old.hideOnline }
        )
        if (changes == EditProfilePatch()) {
            toast("Tidak ada perubahan")
            return
        }
        busy = true
        scope.launch {
            try {
                fill(authGate.call { token -> EditProfileApi.save(token, changes) })
                onChanged()
                toast("Profil disimpan")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(pesanGalat(e))
            }
            busy = false
        }
    }

    var showDecoration by remember { mutableStateOf(false) }
    LaunchedEffect(showDecoration) {
        if (!showDecoration) MyDecor.refresh(authGate)
    }
    if (showDecoration) {
        DecorationScreen(authGate = authGate, onBack = { showDecoration = false })
        return
    }

    var showBackground by remember { mutableStateOf(false) }
    if (showBackground) {
        EditBackgroundScreen(
            authGate = authGate,
            avatarUrl = profile?.avatarUrl,
            onBack = { showBackground = false },
            onChanged = onChanged
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BlueTheme.Bg)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        val p = profile
        val scroll = rememberScrollState()
        val epFade = remember { Animatable(1f) }
        LaunchedEffect(p?.avatarUrl) {
            epFade.snapTo(0f)
            epFade.animateTo(1f, tween(300))
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll, overscrollEffect = rememberElasticOverscroll())) {
            val chosen = rememberSelectedBackground(authGate)
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(modifier = Modifier.padding(bottom = 56.dp).fillMaxWidth().aspectRatio(16f / 9f)) {
                        BackgroundView(chosen, Modifier.fillMaxSize().clipToBounds())
                        Box(modifier = Modifier.align(Alignment.BottomCenter).offset(y = 2.dp).fillMaxWidth().height(80.dp).background(Brush.verticalGradient(0f to BlueTheme.Bg.copy(alpha = 0f), 0.9f to BlueTheme.Bg, 1f to BlueTheme.Bg)))
                    }
                    Box(modifier = Modifier.size(112.dp)) {
                        val border = MyDecor.border
                        Box(modifier = Modifier.fillMaxSize().alpha(epFade.value), contentAlignment = Alignment.Center) {
                            if (border != null) {
                                DecorAvatar(border, p?.avatarUrl, 82.dp, p?.displayName ?: "", BlueTheme.Panel)
                            } else {
                                RemoteImage(
                                    url = p?.avatarUrl,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape).border(2.dp, BlueTheme.Cyan, CircleShape)
                                )
                            }
                        }
                        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                            EpCameraButton {
                                if (p != null && !busy) {
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            }
                        }
                    }
                }
                // Bayangan supaya judul tetap terbaca di atas background terang.
                Box(modifier = Modifier.fillMaxWidth().height(96.dp).background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent))))
                
            }

            if (p == null) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (failed.isNotEmpty()) {
                        Text(failed, color = BlueTheme.Soft, fontSize = 14.sp, textAlign = TextAlign.Center)
                        TextButton(onClick = { reloadKey += 1 }) { Text("Coba lagi", color = BlueTheme.Cyan) }
                    } else {
                        CircularProgressIndicator(color = BlueTheme.Cyan)
                    }
                }
            } else {
                EpSection("Identitas") {
                    EpRow("Nama", name.ifBlank { "Belum diisi" }) { sheet = "name" }
                    EpLine()
                    EpRow("Username", "@" + username.ifBlank { "Belum diisi" }) { sheet = "username" }
                    EpLine()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Email", color = Color.White, fontSize = 15.sp)
                        Text(
                            text = if (showEmail) p.email else "********",
                            color = BlueTheme.Soft,
                            fontSize = 13.sp,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f).padding(start = 12.dp)
                        )
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).clickable { showEmail = !showEmail },
                            contentAlignment = Alignment.Center
                        ) { EpEyeIcon(showEmail) }
                    }
                    EpLine()
                    EpRow("Bio", bio.ifBlank { "Belum diisi" }) { sheet = "bio" }
                }
                EpSection("Privasi") {
                    EpRow("Nonaktifkan Status online", if (hideOnline) "Aktif" else "Nonaktif", dot = if (hideOnline) BlueTheme.Cyan else BlueTheme.Soft) { sheet = "online" }
                }
                EpSection("Edit lainnya") {
                    EpRow("Plat Level Custom", "Segera hadir", enabled = false) {}
                    EpLine()
                    EpRow("Plat gelar custom", "Segera hadir", enabled = false) {}
                    EpLine()
                    EpRow("Koleksi Saya", "Buka") { showDecoration = true }
                }
                Spacer(Modifier.height(8.dp))
            val source = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp)
                    .height(48.dp)
                    .bluePress(source)
                    .then(if (dirty) Modifier.blueGlossy() else Modifier.blueSolid(radius = 14.dp, color = BlueTheme.Panel))
                    .clickable(interactionSource = source, indication = null, enabled = dirty && !busy) { save() },
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                } else {
                    Text("SIMPAN", color = if (dirty) Color.White else BlueTheme.Soft, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        }
        Row(
                    modifier = Modifier.fillMaxWidth().background((scroll.value / 240f).coerceIn(0f, 1f).let { a -> Brush.verticalGradient(0f to BlueTheme.Bg.copy(alpha = a), 0.75f to BlueTheme.Bg.copy(alpha = a), 1f to BlueTheme.Bg.copy(alpha = 0f)) }).statusBarsPadding().padding(start = 4.dp, end = 4.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable { leave() },
                        contentAlignment = Alignment.Center
                    ) { EpBackIcon() }
                    Text("Edit Profil", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    EpCameraButton { showBackground = true }
                    Spacer(Modifier.width(8.dp))
                }
        }
    }

    if (askLeave) {
        Dialog(onDismissRequest = { askLeave = false }) {
            Box(contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .padding(top = 40.dp)
                        .fillMaxWidth()
                        .blueGlass()
                        .padding(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Perubahan belum disimpan", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("Kalau keluar sekarang, perubahan pada profil akan hilang.", color = BlueTheme.Ice, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable { askLeave = false },
                            contentAlignment = Alignment.Center
                        ) { Text("Tetap edit", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF4444))
                                .clickable { askLeave = false; onBack() },
                            contentAlignment = Alignment.Center
                        ) { Text("Keluar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    }
                }
                Box(
                    modifier = Modifier.size(80.dp).clip(CircleShape).background(Color(0x80E53935)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        val w = size.width
                        val h = size.height
                        val triangle = Path().apply {
                            moveTo(w * 0.5f, 0f)
                            lineTo(w, h * 0.9f)
                            lineTo(0f, h * 0.9f)
                            close()
                        }
                        drawPath(triangle, Color(0xFFE8003A))
                        drawLine(Color.Black, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), w * 0.1f, StrokeCap.Round)
                        drawCircle(Color.Black, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.76f))
                    }
                }
            }
        }
    }

    val current = profile
    if (sheet.isNotEmpty() && current != null) {
        val kind = sheet
        var draft by remember(kind) {
            mutableStateOf(if (kind == "name") name else if (kind == "username") username else bio)
        }
        val locked = kind == "username" && current.usernameNextChangeAt != null

        fun done() {
            if (kind == "name") {
                val value = draft.trim()
                if (value.isEmpty()) {
                    toast("Kolom nama wajib di isi")
                    return
                }
                if (value != current.displayName && !EpNameRule.matches(value)) {
                    toast("Nama 2-16 karakter: huruf biasa, angka, dan spasi.")
                    return
                }
                if (value.length > 16) {
                    toast("Nama maksimal 16 karakter. Pendekkan dulu.")
                    return
                }
                name = value
            } else if (kind == "username" && !locked) {
                if (draft.isEmpty() && !current.username.isNullOrEmpty()) {
                    toast("Username tidak boleh dikosongkan.")
                    return
                }
                if (draft.isNotEmpty() && draft != current.username && !EpUserRule.matches(draft)) {
                    toast("Username 3-20 karakter: huruf kecil, angka, titik, garis bawah.")
                    return
                }
                username = draft
            } else if (kind == "bio") {
                bio = draft.trim()
            }
            sheet = ""
        }

        Dialog(
            onDismissRequest = { sheet = "" },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { sheet = "" } },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .blueGlass()
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { sheet = "" }) { Text("X", color = Color.White, fontSize = 16.sp) }
                        Text(
                            text = when (kind) {
                                "name" -> "Edit nama"
                                "username" -> "Edit Username"
                                "bio" -> "Edit bio"
                                else -> "Status online"
                            },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (kind != "online") {
                            TextButton(onClick = { done() }) { Text("Selesai", color = BlueTheme.Cyan, fontSize = 15.sp) }
                        }
                    }
                    if (kind == "online") {
                        Row(
                            modifier = Modifier.fillMaxWidth().blueSolid(color = BlueTheme.Panel).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Nonaktifkan Status online!", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Orang lain tidak melihat kamu sedang online maupun kapan terakhir aktif", color = BlueTheme.Ice, fontSize = 12.sp)
                            }
                            Switch(
                                checked = hideOnline,
                                onCheckedChange = { hideOnline = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = BlueTheme.Electric, checkedThumbColor = Color.White)
                            )
                        }
                        Text("Tekan SIMPAN agar tersimpan.", color = BlueTheme.Soft, fontSize = 12.sp)
                    } else {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { text ->
                                draft = when (kind) {
                                    "username" -> text.lowercase().replace("@", "").take(20)
                                    "bio" -> text.take(150)
                                    else -> text.take(16)
                                }
                            },
                            enabled = !locked,
                            singleLine = kind != "bio",
                            leadingIcon = if (kind == "username") {
                                { Text("@", color = BlueTheme.Cyan, fontSize = 16.sp) }
                            } else null,
                            placeholder = {
                                Text(
                                    text = when (kind) {
                                        "name" -> "Masukan namamu....."
                                        "username" -> "Ketik....."
                                        else -> "Masukan bio singkat......"
                                    },
                                    color = BlueTheme.Soft
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                disabledTextColor = BlueTheme.Soft,
                                focusedBorderColor = BlueTheme.Cyan,
                                unfocusedBorderColor = BlueTheme.Deep,
                                cursorColor = BlueTheme.Cyan
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = when {
                                locked -> "Username bisa diganti lagi mulai " + epDate(current.usernameNextChangeAt) + "."
                                kind == "name" -> "Pakai huruf biasa. Huruf khusus tidak bisa disimpan, hias namamu di dekorasi! (${draft.length}/16)"
                                kind == "username" -> "Perhatikan! Username bisa diganti lagi setelah 7 hari. Gunakan huruf kecil, angka, titik, atau garis bawah."
                                else -> "${draft.length}/150"
                            },
                            color = BlueTheme.Ice,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun epDate(iso: String?): String {
    return try {
        val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        input.timeZone = TimeZone.getTimeZone("UTC")
        val date = input.parse((iso ?: "").take(19))!!
        SimpleDateFormat("d MMMM yyyy HH:mm", Locale.forLanguageTag("id-ID")).format(date)
    } catch (e: Exception) {
        "7 hari lagi"
    }
}

@Composable
private fun EpSection(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, color = BlueTheme.Cyan, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth().blueSolid()) { content() }
    }
}

@Composable
private fun EpRow(label: String, value: String, enabled: Boolean = true, dot: Color? = null, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f).clickable(enabled = enabled, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 15.sp)
        Text(
            text = value,
            color = dot ?: BlueTheme.Soft,
            fontSize = 13.sp,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 10.dp, end = 6.dp)
        )
        if (dot != null) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
        }
        Spacer(Modifier.width(8.dp))
        Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp)) {
            if (enabled) {
                val sw = 2.dp.toPx()
                drawLine(BlueTheme.Ice, Offset(0f, 0f), Offset(size.width, size.height / 2), sw, StrokeCap.Round)
                drawLine(BlueTheme.Ice, Offset(size.width, size.height / 2), Offset(0f, size.height), sw, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun EpLine() {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(1.dp).background(BlueTheme.Deep))
}

@Composable
private fun EpBackIcon() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val sw = 2.5.dp.toPx()
        drawLine(Color.White, Offset(w * 0.85f, h * 0.5f), Offset(w * 0.15f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.2f), sw, StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.15f, h * 0.5f), Offset(w * 0.45f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun EpCameraButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(BlueTheme.Electric)
            .border(2.dp, Color.White, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(Color.White, Offset(0f, h * 0.25f), Size(w, h * 0.65f), CornerRadius(w * 0.12f))
            drawRoundRect(Color.White, Offset(w * 0.3f, h * 0.1f), Size(w * 0.4f, h * 0.25f), CornerRadius(w * 0.08f))
            drawCircle(BlueTheme.Electric, radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.57f))
        }
    }
}

@Composable
private fun EpEyeIcon(open: Boolean) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.8.dp.toPx()
        drawOval(BlueTheme.Ice, Offset(0f, h * 0.22f), Size(w, h * 0.56f), style = Stroke(sw))
        drawCircle(BlueTheme.Ice, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.5f))
        if (!open) {
            drawLine(BlueTheme.Ice, Offset(w * 0.12f, h * 0.88f), Offset(w * 0.88f, h * 0.12f), sw, StrokeCap.Round)
        }
    }
}
