package id.my.reikuroanime.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessaging
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable

@Serializable
private data class PushBody(
    val token: String,
    val update: Boolean,
    val message: Boolean,
    val system: Boolean,
    val giveaway: Boolean,
)

// Notifikasi yang diketuk dan belum dibuka.
data class PushTap(val id: String, val category: String)

object Push {
    private const val URL = "https://api.reikuroanime.my.id/me/push-token"
    private const val PREFS = "reikuro_prefs"
    private val updateTypes = setOf("new_episode", "new_anime", "schedule_changed", "anime_completed")
    private val client = HttpClient(OkHttp) {
        install(ContentNegotiation) { json() }
    }

    var tap by mutableStateOf<PushTap?>(null)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // Saklar Pesan, Sistem, Giveaway. Saklar Update memakai SettingsStore yang sudah ada.
    fun isOn(context: Context, key: String): Boolean = prefs(context).getBoolean("push_" + key, true)

    fun setOn(context: Context, key: String, on: Boolean) {
        prefs(context).edit().putBoolean("push_" + key, on).apply()
    }

    private fun category(type: String): String = when {
        type == "announcement" -> "system"
        type in updateTypes -> "update"
        else -> "other"
    }

    private fun channelOf(type: String): String = when {
        type == "direct_message" -> "pesan"
        type == "giveaway" -> "giveaway"
        type in updateTypes -> "update"
        else -> "sistem"
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        listOf("pesan" to "Pesan", "update" to "Update Anime", "sistem" to "Sistem", "giveaway" to "Giveaway")
            .forEach { (id, name) ->
                manager.createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH))
            }
    }

    fun readIntent(intent: Intent?) {
        val id = intent?.getStringExtra("push_id") ?: return
        tap = PushTap(id, category(intent.getStringExtra("push_type") ?: ""))
        intent.removeExtra("push_id")
    }

    @Suppress("DEPRECATION")
    private suspend fun fcmToken(): String? = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (cont.isActive) cont.resume(if (task.isSuccessful) task.result else null)
        }
    }

    // Kirim token perangkat dan pilihan saklar ke server.
    suspend fun register(context: Context, authGate: AuthGate, settings: SettingsStore): Boolean {
        prefs(context).edit().putBoolean("push_logged_in", true).apply()
        return try {
            val token = fcmToken() ?: return false
            val body = PushBody(
                token = token,
                update = settings.isNewEpisodeNotifOn(),
                message = isOn(context, "message"),
                system = isOn(context, "system"),
                giveaway = isOn(context, "giveaway"),
            )
            authGate.call { access ->
                val response = client.put(URL) {
                    header(HttpHeaders.Authorization, "Bearer $access")
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
                val code = response.status.value
                if (code !in 200..299) throw ApiException("Gagal mendaftarkan notifikasi.", code)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    // Keluar akun: token perangkat dimatikan dan notifikasi di layar dihapus.
    @Suppress("DEPRECATION")
    fun clear(context: Context) {
        prefs(context).edit().putBoolean("push_logged_in", false).apply()
        tap = null
        try {
            FirebaseMessaging.getInstance().deleteToken()
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.activeNotifications?.forEach {
                if (it.tag?.startsWith("push:") == true) manager.cancel(it.tag, it.id)
            }
        } catch (e: Exception) {
            // Abaikan: Keluar tidak boleh gagal karena notifikasi.
        }
    }

    fun show(context: Context, data: Map<String, String>) {
        if (!prefs(context).getBoolean("push_logged_in", false)) return
        val id = data["id"] ?: return
        val type = data["type"] ?: return
        val on = when (channelOf(type)) {
            "pesan" -> isOn(context, "message")
            "giveaway" -> isOn(context, "giveaway")
            "update" -> SettingsStore(context).isNewEpisodeNotifOn()
            else -> isOn(context, "system")
        }
        if (!on) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        createChannels(context)
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("push_id", id)
            .putExtra("push_type", type)
        val pending = PendingIntent.getActivity(
            context, id.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channelOf(type))
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(data["title"] ?: "Reikuro Anime")
            .setContentText(data["body"] ?: "")
            .setStyle(NotificationCompat.BigTextStyle().bigText(data["body"] ?: ""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        val actor = data["actorId"].orEmpty()
        val tag = if (type == "direct_message" && actor.isNotEmpty()) "push:dm:" + actor else "push:" + id
        context.getSystemService(NotificationManager::class.java)?.notify(tag, 1, notification)
    }
}

// Minta izin notifikasi dan daftarkan perangkat sesudah masuk.
@Composable
fun PushEffects(loggedIn: Boolean, authGate: AuthGate, settings: SettingsStore) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        while (!Push.register(context, authGate, settings)) delay(60000)
    }
}
