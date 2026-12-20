package id.my.reikuroanime.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// Penghubung kecil antara layar Watch dan MainActivity untuk Picture-in-Picture.
object PipState {
    // True kalau perangkat mendukung PiP. Diisi MainActivity sebelum layar dibuat.
    var supported: Boolean = false

    // True selama layar Watch sedang memutar video (boleh masuk PiP otomatis).
    var armed by mutableStateOf(false)
        private set

    // True saat jendela PiP aktif.
    var inPip by mutableStateOf(false)

    // Diisi MainActivity: dipanggil saat armed berubah.
    var onArmedChanged: (() -> Unit)? = null

    // Diisi MainActivity: masuk PiP sekarang.
    var enterNow: (() -> Unit)? = null

    fun setArmed(value: Boolean) {
        if (armed != value) {
            armed = value
            onArmedChanged?.invoke()
        }
    }

    fun enter() {
        enterNow?.invoke()
    }
}
