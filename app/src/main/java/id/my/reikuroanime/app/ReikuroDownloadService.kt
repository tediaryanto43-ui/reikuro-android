package id.my.reikuroanime.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// Layanan latar belakang untuk mengunduh satu episode ke galeri.
class ReikuroDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var lastTick = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val url = intent?.getStringExtra(EXTRA_URL)
        val fileName = intent?.getStringExtra(EXTRA_FILE) ?: ""
        val label = intent?.getStringExtra(EXTRA_LABEL) ?: fileName
        ensureChannel()
        ServiceCompat.startForeground(
            this,
            NOTIF_PROGRESS,
            progressNotification(label, 0L, -1L),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        )
        if (url == null || job != null) {
            if (job == null) {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            return START_NOT_STICKY
        }
        job = scope.launch {
            val result: DownloadResult = try {
                EpisodeDownloader.download(this@ReikuroDownloadService, url, fileName) { done, total ->
                    report(label, done, total)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                DownloadResult.Failed("Unduhan gagal.")
            }
            finish(label, result)
            ServiceCompat.stopForeground(this@ReikuroDownloadService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        running = false
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Download episode",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    private fun report(label: String, done: Long, total: Long) {
        val now = System.currentTimeMillis()
        if (now - lastTick < 700) return
        lastTick = now
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_PROGRESS, progressNotification(label, done, total))
    }

    private fun progressNotification(label: String, done: Long, total: Long): Notification {
        val b = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Mengunduh episode")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        if (total > 0) {
            val pct = (done * 100 / total).toInt().coerceIn(0, 100)
            b.setContentText(label + " - " + pct + "%")
            b.setProgress(100, pct, false)
        } else {
            b.setContentText(label)
            b.setProgress(0, 0, true)
        }
        return b.build()
    }

    private fun finish(label: String, result: DownloadResult) {
        val nm = getSystemService(NotificationManager::class.java)
        val b = NotificationCompat.Builder(this, CHANNEL_ID)
            .setAutoCancel(true)
        when (result) {
            is DownloadResult.Saved -> {
                val view = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(result.uri, "video/mp4")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val pending = PendingIntent.getActivity(
                    this,
                    0,
                    view,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle("Download selesai")
                    .setContentText(label + " tersimpan di Movies/Reikuro")
                    .setContentIntent(pending)
            }
            is DownloadResult.Failed -> {
                b.setSmallIcon(android.R.drawable.stat_sys_warning)
                    .setContentTitle("Download gagal")
                    .setContentText(result.message)
            }
        }
        nm.notify(NOTIF_DONE, b.build())
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIF_PROGRESS = 2000
        private const val NOTIF_DONE = 2001
        private const val EXTRA_URL = "url"
        private const val EXTRA_FILE = "file"
        private const val EXTRA_LABEL = "label"

        // True selama ada unduhan berjalan. Batas D1: satu unduhan sekali jalan.
        @Volatile
        var running = false

        // False kalau masih ada unduhan berjalan atau layanan gagal dimulai.
        fun start(context: Context, url: String, fileName: String, label: String): Boolean {
            if (running) return false
            running = true
            return try {
                val intent = Intent(context, ReikuroDownloadService::class.java)
                    .putExtra(EXTRA_URL, url)
                    .putExtra(EXTRA_FILE, fileName)
                    .putExtra(EXTRA_LABEL, label)
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: Exception) {
                running = false
                false
            }
        }
    }
}
