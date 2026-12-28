package id.my.reikuroanime.app

import android.content.Context

// Pengaturan aplikasi yang disimpan di HP (bukan rahasia, berkas yang sama dengan onboarding).
class SettingsStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("reikuro_prefs", Context.MODE_PRIVATE)

    // Notifikasi Update Anime (episode baru dari anime yang di-Subscribe). Bawaan: hidup.
    fun isNewEpisodeNotifOn(): Boolean = prefs.getBoolean(KEY_NEW_EPISODE, true)

    fun setNewEpisodeNotifOn(on: Boolean) {
        prefs.edit().putBoolean(KEY_NEW_EPISODE, on).apply()
    }


    // Mode Lite. commit() supaya pasti tersimpan sebelum aplikasi dimulai ulang.
    fun isLiteOn(): Boolean = prefs.getBoolean("lite_mode", false)

    fun setLiteOn(on: Boolean) {
        prefs.edit().putBoolean("lite_mode", on).commit()
    }

    fun isLiteCommentOn(): Boolean = prefs.getBoolean("lite_comment", false)

    fun setLiteCommentOn(on: Boolean) {
        prefs.edit().putBoolean("lite_comment", on).apply()
    }

    fun isTitleSoundOn(): Boolean = prefs.getBoolean("title_sound", true)

    fun setTitleSoundOn(on: Boolean) {
        prefs.edit().putBoolean("title_sound", on).apply()
    }

    private companion object {
        const val KEY_NEW_EPISODE = "notif_new_episode"
    }
}
