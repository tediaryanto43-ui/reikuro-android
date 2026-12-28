package id.my.reikuroanime.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import coil3.SingletonImageLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private const val ADMIN_EMAIL = "admin@reikuroanime.my.id"
private val SettingRed = Color(0xFFDC3545)
private val SettingIconBg = Color(0xFF163A5F)
private val SettingDangerBg = Color(0xFF3A1717)

// Total ukuran semua file di folder cache aplikasi (termasuk cache gambar).
private fun cacheBytes(context: Context): Long {
    return context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

private fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val id = Locale.forLanguageTag("id-ID")
    return when {
        mb >= 1.0 -> String.format(id, "%.1f MB", mb)
        kb >= 1.0 -> String.format(id, "%.0f KB", kb)
        else -> "0 KB"
    }
}

private fun appVersion(context: Context): String {
    return try {
        val name = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        "v" + (name ?: "?")
    } catch (e: Exception) {
        "-"
    }
}

// Membuka aplikasi email ke alamat admin. Kalau tidak ada aplikasi email, tampil pesan.
private fun sendMail(context: Context, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(ADMIN_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak ada aplikasi email di HP ini.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SettingsScreen(
    session: SessionResponse,
    authGate: AuthGate,
    settingsStore: SettingsStore,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNotifChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sub by rememberSaveable { mutableStateOf(0) }
    var showNotif by remember { mutableStateOf(false) }
    var notifOn by remember { mutableStateOf(settingsStore.isNewEpisodeNotifOn()) }
    var suaraOn by remember { mutableStateOf(settingsStore.isTitleSoundOn()) }
    var cacheSize by remember { mutableStateOf<Long?>(null) }
    // 0 = tanpa dialog, 1 = hapus cache, 2 = keluar, 3 = hapus akun, 4 = privasi, 5 = syarat
    var dialog by remember { mutableStateOf(0) }
    var loggingOut by remember { mutableStateOf(false) }
    // null = tanpa popup; true/false = Mode Lite baru diaktifkan/dinonaktifkan.
    var liteAsk by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        cacheSize = withContext(Dispatchers.IO) { cacheBytes(context) }
    }

    BackHandler {
        if (sub != 0) sub = 0 else onBack()
    }

    if (sub == 1) {
        LinkedAccountScreen(authGate = authGate, onBack = { sub = 0 })
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(HomeBg)
        ) {
            SettingsTopBar(title = "Pengaturan", onBack = onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                SectionLabel("Mode aplikasi")
                ModeLiteCard(settingsStore, onLiteChanged = { liteAsk = it })
                SectionLabel("Pengaturan Aplikasi")
                SettingCard {
                    SettingRow(
                        kind = 0,
                        title = "Notifikasi",
                        subtitle = "Atur preferensi notifikasi",
                        onClick = { showNotif = true }
                    )
                    RowDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(start = 58.dp)) {
                            Text("Suara Gelar", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Bunyi saat gelar baru terbuka", color = HomeDim, fontSize = 13.sp)
                        }
                        Switch(
                            checked = suaraOn,
                            onCheckedChange = {
                                suaraOn = it
                                settingsStore.setTitleSoundOn(it)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF000000), checkedTrackColor = HomeGold)
                        )
                    }
                    RowDivider()
                    val sizeText = cacheSize?.let { formatBytes(it) } ?: "..."
                    SettingRow(
                        kind = 1,
                        title = "Pengaturan Cache",
                        subtitle = "Bersihkan cache ($sizeText)",
                        onClick = { dialog = 1 }
                    )
                }
                SectionLabel("Akun")
                SettingCard {
                    SettingRow(
                        kind = 2,
                        title = "Akun Terhubung",
                        subtitle = null,
                        onClick = { sub = 1 }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                SettingCard {
                    SettingRow(
                        kind = 3,
                        title = "Keluar",
                        subtitle = "Keluar dari akun Anda",
                        danger = true,
                        onClick = { dialog = 2 }
                    )
                    RowDivider()
                    SettingRow(
                        kind = 4,
                        title = "Hapus Akun",
                        subtitle = "Hapus akun dan semua datanya",
                        danger = true,
                        onClick = { dialog = 3 }
                    )
                }
                SectionLabel("Tentang Aplikasi")
                SettingCard {
                    SettingRow(
                        kind = 5,
                        title = "Kebijakan Privasi",
                        subtitle = "Lihat kebijakan privasi kami",
                        onClick = { dialog = 4 }
                    )
                    RowDivider()
                    SettingRow(
                        kind = 5,
                        title = "Syarat & Ketentuan",
                        subtitle = "Lihat syarat dan ketentuan",
                        onClick = { dialog = 5 }
                    )
                    RowDivider()
                    SettingRow(
                        kind = 6,
                        title = "Hubungi Kami",
                        subtitle = ADMIN_EMAIL,
                        showChevron = false,
                        onClick = { sendMail(context, "Pertanyaan Reikuro Anime") }
                    )
                    RowDivider()
                    SettingRow(
                        kind = 7,
                        title = "Versi Aplikasi",
                        subtitle = appVersion(context),
                        showChevron = false,
                        onClick = null
                    )
                }
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(32.dp)
                )
            }
        }
    }

    liteAsk?.let { on -> RestartSheet(on, onLater = { liteAsk = null }) }

    if (showNotif) {
        AlertDialog(
            onDismissRequest = { showNotif = false },
            containerColor = Color(0xFF0A2E63),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFB9E5FF),
            title = { Text("Pengaturan Notifikasi", fontWeight = FontWeight.Bold) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Update Anime",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Informasi episode baru dari anime yang kamu Subscribe. Kalau mati, titik di lonceng beranda tidak muncul.",
                            color = HomeDim,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = notifOn,
                        onCheckedChange = {
                            notifOn = it
                            settingsStore.setNewEpisodeNotifOn(it)
                            onNotifChanged(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF000000),
                            checkedTrackColor = HomeGold,
                            checkedBorderColor = HomeGold,
                            uncheckedThumbColor = Color(0xFF9AAAC0),
                            uncheckedTrackColor = Color(0xFF163A5F),
                            uncheckedBorderColor = Color(0xFF64748B)
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotif = false }) {
                    Text("Selesai", color = HomeGold, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (dialog == 1) {
        SettingsDialog(
            title = "Bersihkan cache?",
            text = "Gambar yang tersimpan akan dihapus dan dimuat ulang saat dibutuhkan.",
            confirm = "Bersihkan",
            dismiss = "Batal",
            danger = false,
            onConfirm = {
                dialog = 0
                scope.launch {
                    withContext(Dispatchers.IO) {
                        val loader = SingletonImageLoader.get(context)
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                    }
                    cacheSize = withContext(Dispatchers.IO) { cacheBytes(context) }
                    Toast.makeText(context, "Cache dibersihkan", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialog = 0 }
        )
    }

    if (dialog == 2) {
        SettingsDialog(
            title = "Keluar dari akun?",
            text = "Kamu perlu masuk lagi dengan Google untuk memakai Reikuro Anime.",
            confirm = "Keluar",
            dismiss = "Batal",
            danger = true,
            onConfirm = {
                dialog = 0
                if (!loggingOut) {
                    loggingOut = true
                    scope.launch {
                        try {
                            AuthApi.logout(session.refreshToken)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            // Abaikan: Keluar tidak boleh macet karena jaringan.
                        }
                        try {
                            CredentialManager.create(context)
                                .clearCredentialState(ClearCredentialStateRequest())
                        } catch (e: Exception) {
                            // Abaikan: Keluar tidak boleh macet karena Credential Manager.
                        }
                        onLogout()
                    }
                }
            },
            onDismiss = { dialog = 0 }
        )
    }

    if (dialog == 3) {
        SettingsDialog(
            title = "Hapus akun?",
            text = "Penghapusan akun dan datanya dilakukan oleh admin. Kirim email ke $ADMIN_EMAIL dari email akunmu.",
            confirm = "Kirim email",
            dismiss = "Batal",
            danger = true,
            onConfirm = {
                dialog = 0
                sendMail(context, "Permintaan hapus akun")
            },
            onDismiss = { dialog = 0 }
        )
    }

    if (dialog == 4) {
        InfoDialog(title = "Privacy Policy", text = PRIVACY_TEXT, onClose = { dialog = 0 })
    }
    if (dialog == 5) {
        InfoDialog(title = "Terms of Service", text = TERMS_TEXT, onClose = { dialog = 0 })
    }
}

@Composable
private fun LinkedAccountScreen(authGate: AuthGate, onBack: () -> Unit) {
    var account by remember { mutableStateOf<Account?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        error = null
        try {
            account = authGate.call { token -> AuthApi.me(token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = pesanGalat(e)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HomeBg)
    ) {
        SettingsTopBar(title = "Akun Terhubung", onBack = onBack)
        val acc = account
        val err = error
        if (acc != null) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingCard {
                    SettingRow(
                        kind = 2,
                        title = "Google",
                        subtitle = "Masuk dengan akun Google",
                        showChevron = false,
                        onClick = null
                    )
                    RowDivider()
                    SettingRow(
                        kind = 6,
                        title = "Email",
                        subtitle = acc.email,
                        showChevron = false,
                        onClick = null
                    )
                    RowDivider()
                    SettingRow(
                        kind = 5,
                        title = "Verifikasi email",
                        subtitle = if (acc.emailVerified) "Sudah terverifikasi" else "Belum terverifikasi",
                        showChevron = false,
                        onClick = null
                    )
                }
            }
        } else if (err != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Gagal memuat: " + err,
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { reloadKey += 1 },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HomeGold,
                        contentColor = Color(0xFF000000)
                    )
                ) {
                    Text("Coba lagi")
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = HomeGold)
            }
        }
    }
}

@Composable
private fun SettingsTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val w = size.width
                val h = size.height
                val sw = w * 0.09f
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.85f, h * 0.5f),
                    end = Offset(w * 0.15f, h * 0.5f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                val head = Path().apply {
                    moveTo(w * 0.45f, h * 0.2f)
                    lineTo(w * 0.15f, h * 0.5f)
                    lineTo(w * 0.45f, h * 0.8f)
                }
                drawPath(
                    head,
                    Color.White,
                    style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsDialog(
    title: String,
    text: String,
    confirm: String,
    dismiss: String,
    danger: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A2E63),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFB9E5FF),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirm,
                    color = if (danger) SettingRed else HomeGold,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = dismiss, color = HomeDim)
            }
        }
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = HomeDim,
        fontSize = 14.sp,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 10.dp)
    )
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(HomeCard)
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 72.dp)
            .height(1.dp)
            .background(Color(0xFF163A5F))
    )
}

@Composable
private fun SettingRow(
    kind: Int,
    title: String,
    subtitle: String?,
    danger: Boolean = false,
    showChevron: Boolean = true,
    onClick: (() -> Unit)?
) {
    val base = Modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 14.dp, vertical = 12.dp)
    Row(modifier = base, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (danger) SettingDangerBg else SettingIconBg),
            contentAlignment = Alignment.Center
        ) {
            SettingIcon(kind, if (danger) SettingRed else Color(0xFFB9E5FF))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (danger) SettingRed else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (subtitle != null) {
                Text(text = subtitle, color = HomeDim, fontSize = 13.sp)
            }
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            Canvas(modifier = Modifier.size(16.dp)) {
                val w = size.width
                val h = size.height
                val p = Path().apply {
                    moveTo(w * 0.35f, h * 0.2f)
                    lineTo(w * 0.65f, h * 0.5f)
                    lineTo(w * 0.35f, h * 0.8f)
                }
                drawPath(
                    p,
                    Color(0xFF9AAAC0),
                    style = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

// Ikon digambar sendiri: 0 lonceng, 1 penyimpanan, 2 orang, 3 keluar, 4 sampah,
// 5 info, 6 surat, 7 ponsel.
@Composable
private fun SettingIcon(kind: Int, tint: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            0 -> {
                val p = Path().apply {
                    moveTo(w * 0.2f, h * 0.72f)
                    lineTo(w * 0.8f, h * 0.72f)
                    lineTo(w * 0.7f, h * 0.6f)
                    lineTo(w * 0.7f, h * 0.42f)
                    cubicTo(w * 0.7f, h * 0.18f, w * 0.3f, h * 0.18f, w * 0.3f, h * 0.42f)
                    lineTo(w * 0.3f, h * 0.6f)
                    close()
                }
                drawPath(p, tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.42f, h * 0.86f),
                    end = Offset(w * 0.58f, h * 0.86f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            1 -> {
                for (i in 0..2) {
                    drawRoundRect(
                        color = tint,
                        topLeft = Offset(w * 0.18f, h * (0.16f + i * 0.28f)),
                        size = Size(w * 0.64f, h * 0.2f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                        style = stroke
                    )
                }
            }
            2 -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.18f,
                    center = Offset(w * 0.5f, h * 0.32f),
                    style = stroke
                )
                val p = Path().apply {
                    moveTo(w * 0.2f, h * 0.88f)
                    cubicTo(w * 0.2f, h * 0.6f, w * 0.8f, h * 0.6f, w * 0.8f, h * 0.88f)
                }
                drawPath(p, tint, style = stroke)
            }
            3 -> {
                val door = Path().apply {
                    moveTo(w * 0.45f, h * 0.2f)
                    lineTo(w * 0.2f, h * 0.2f)
                    lineTo(w * 0.2f, h * 0.8f)
                    lineTo(w * 0.45f, h * 0.8f)
                }
                drawPath(door, tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.4f, h * 0.5f),
                    end = Offset(w * 0.85f, h * 0.5f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                val head = Path().apply {
                    moveTo(w * 0.7f, h * 0.35f)
                    lineTo(w * 0.85f, h * 0.5f)
                    lineTo(w * 0.7f, h * 0.65f)
                }
                drawPath(head, tint, style = stroke)
            }
            4 -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.2f, h * 0.28f),
                    end = Offset(w * 0.8f, h * 0.28f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                val handle = Path().apply {
                    moveTo(w * 0.4f, h * 0.28f)
                    lineTo(w * 0.4f, h * 0.18f)
                    lineTo(w * 0.6f, h * 0.18f)
                    lineTo(w * 0.6f, h * 0.28f)
                }
                drawPath(handle, tint, style = stroke)
                val body = Path().apply {
                    moveTo(w * 0.27f, h * 0.28f)
                    lineTo(w * 0.32f, h * 0.85f)
                    lineTo(w * 0.68f, h * 0.85f)
                    lineTo(w * 0.73f, h * 0.28f)
                }
                drawPath(body, tint, style = stroke)
            }
            5 -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.38f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.04f,
                    center = Offset(w * 0.5f, h * 0.33f)
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.5f, h * 0.46f),
                    end = Offset(w * 0.5f, h * 0.7f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            6 -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                val v = Path().apply {
                    moveTo(w * 0.14f, h * 0.3f)
                    lineTo(w * 0.5f, h * 0.56f)
                    lineTo(w * 0.86f, h * 0.3f)
                }
                drawPath(v, tint, style = stroke)
            }
            8 -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f)
                    lineTo(w * 0.62f, h * 0.38f)
                    lineTo(w * 0.92f, h * 0.5f)
                    lineTo(w * 0.62f, h * 0.62f)
                    lineTo(w * 0.5f, h * 0.92f)
                    lineTo(w * 0.38f, h * 0.62f)
                    lineTo(w * 0.08f, h * 0.5f)
                    lineTo(w * 0.38f, h * 0.38f)
                    close()
                }
                drawPath(p, tint, style = stroke)
            }
            else -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.3f, h * 0.12f),
                    size = Size(w * 0.4f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.44f, h * 0.76f),
                    end = Offset(w * 0.56f, h * 0.76f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
