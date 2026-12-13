package com.aurova.music.data

import android.content.Context

/** Small on/off options from Settings › Lainnya. Plain SharedPreferences so the service can read them too. */
object ExtraPrefs {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("aurova_extra", Context.MODE_PRIVATE)
    fun prefs(c: Context) = p(c)

    const val SKIP_SILENCE = "skipSilence"
    const val KEEP_AWAKE = "keepAwake"

    fun skipSilence(c: Context) = p(c).getBoolean(SKIP_SILENCE, false)
    fun keepScreenOn(c: Context) = p(c).getBoolean(KEEP_AWAKE, false)
    fun set(c: Context, key: String, v: Boolean) = p(c).edit().putBoolean(key, v).apply()
}
