package id.my.reikuroanime.app

import android.content.Context

class OnboardingStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("reikuro_prefs", Context.MODE_PRIVATE)

    fun isDone(): Boolean = prefs.getBoolean(KEY_DONE, false)

    fun markDone() {
        prefs.edit().putBoolean(KEY_DONE, true).apply()
    }

    private companion object {
        const val KEY_DONE = "onboarding_done"
    }
}
