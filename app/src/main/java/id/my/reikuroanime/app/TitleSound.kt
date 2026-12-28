package id.my.reikuroanime.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val RATE = 22050

// Nada dibuat lewat kode. Makin tinggi tingkat, makin banyak nadanya.
suspend fun playTitleSound(tier: Int) {
    val notes = listOf(523.25, 659.25, 783.99, 1046.5, 1318.5, 1568.0).take(tier.coerceIn(1, 5) + 1)
    val step = RATE / 9
    val data = ShortArray(step * notes.size + RATE / 2)
    notes.forEachIndexed { n, hz ->
        val start = n * step
        for (i in 0 until data.size - start) {
            val t = i.toDouble() / RATE
            val v = sin(2 * PI * hz * t) * exp(-7.0 * t) * minOf(1.0, t * 200) * 6000
            data[start + i] = (data[start + i] + v).toInt().coerceIn(-32767, 32767).toShort()
        }
    }
    var track: AudioTrack? = null
    try {
        track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(data.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        track.play()
        delay(data.size * 1000L / RATE)
    } catch (e: IllegalStateException) {
        // Perangkat menolak memutar: popup tetap tampil tanpa suara.
    } catch (e: UnsupportedOperationException) {
        // Format tidak didukung: tanpa suara.
    } finally {
        track?.release()
    }
}
