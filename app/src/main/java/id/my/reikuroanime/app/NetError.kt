package id.my.reikuroanime.app

import java.io.IOException
import java.io.InterruptedIOException

private const val GALAT_UMUM = "Terjadi galat. Silakan coba lagi."

// Satu-satunya tempat mengubah galat menjadi pesan untuk pengguna.
fun pesanGalat(e: Throwable): String = when {
    e is ApiException -> e.message ?: GALAT_UMUM
    e is InterruptedIOException -> "Koneksi terlalu lambat. Coba lagi."
    e is IOException -> "Tidak ada koneksi internet. Periksa jaringan, lalu coba lagi."
    // Pesan buatan aplikasi sendiri: Exception("...") berbahasa Indonesia.
    e.javaClass == Exception::class.java -> e.message ?: GALAT_UMUM
    else -> GALAT_UMUM
}
