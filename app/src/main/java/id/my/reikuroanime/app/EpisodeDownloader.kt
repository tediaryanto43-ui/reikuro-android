package id.my.reikuroanime.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

// Hasil mengunduh satu episode ke galeri.
sealed interface DownloadResult {
    data class Saved(val uri: Uri) : DownloadResult
    data class Failed(val message: String) : DownloadResult
}

object EpisodeDownloader {
    private val client = HttpClient(OkHttp)
    private val badChars = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val spaces = Regex("\\s+")

    // Simpan ke Movies/Reikuro lewat MediaStore butuh Android 10 ke atas.
    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    // Nama file aman: tanpa karakter terlarang, maksimal 120 huruf.
    fun safeName(raw: String): String {
        val cleaned = raw.replace(badChars, " ").replace(spaces, " ").trim()
        return cleaned.take(120).trim().ifBlank { "Reikuro Anime" }
    }

    // Mengunduh url ke galeri. fileName tanpa akhiran .mp4.
    // onProgress(selesai, total): total -1 kalau server tidak memberi ukuran.
    suspend fun download(
        context: Context,
        url: String,
        fileName: String,
        onProgress: (Long, Long) -> Unit,
    ): DownloadResult {
        if (!isSupported()) {
            return DownloadResult.Failed("Download butuh Android 10 ke atas.")
        }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, safeName(fileName) + ".mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Reikuro")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return DownloadResult.Failed("Tidak bisa membuat file di galeri.")
        var ok = false
        try {
            val result: DownloadResult = client.prepareGet(url).execute { response ->
                val code = response.status.value
                if (code !in 200..299) {
                    return@execute DownloadResult.Failed("Server menolak unduhan (kode $code).")
                }
                val total = response.headers[HttpHeaders.ContentLength]?.toLongOrNull() ?: -1L
                val out = resolver.openOutputStream(uri)
                    ?: return@execute DownloadResult.Failed("Tidak bisa menulis file.")
                val finished = withContext(Dispatchers.IO) {
                    var count = 0L
                    response.bodyAsChannel().toInputStream().use { input ->
                        out.use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                count += n
                                ensureActive()
                                onProgress(count, total)
                            }
                        }
                    }
                    count
                }
                if (total > 0 && finished != total) {
                    return@execute DownloadResult.Failed("Unduhan terputus. Coba lagi.")
                }
                DownloadResult.Saved(uri)
            }
            if (result is DownloadResult.Saved) {
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                ok = true
            }
            return result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return DownloadResult.Failed("Unduhan gagal. Periksa koneksi.")
        } finally {
            if (!ok) {
                try {
                    resolver.delete(uri, null, null)
                } catch (e: Exception) {
                }
            }
        }
    }
}
