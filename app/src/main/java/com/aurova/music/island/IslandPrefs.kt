package com.aurova.music.island

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings

/** Dynamic Island settings, stored on the device. */
object IslandPrefs {
    const val BLACK = 0; const val WHITE = 1; const val AUTO = 2
    const val BLUR = 3; const val CLEAR = 4; const val COVER = 5; const val GRADIENT = 6

    private const val FILE = "island"
    fun prefs(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean("enabled", v).apply()
    fun style(c: Context) = prefs(c).getInt("style", BLACK)
    fun setStyle(c: Context, v: Int) = prefs(c).edit().putInt("style", v).apply()
    /** 0 = small, 1 = medium, 2 = large. */
    fun size(c: Context) = prefs(c).getInt("size", 1)
    fun setSize(c: Context, v: Int) = prefs(c).edit().putInt("size", v).apply()
    /** Vertical nudge in dp (0..40) so it never collides with the status bar. */
    fun offset(c: Context) = prefs(c).getInt("offset", 0)
    fun setOffset(c: Context, v: Int) = prefs(c).edit().putInt("offset", v).apply()
    fun reset(c: Context) = prefs(c).edit().clear().apply()

    fun hasPermission(c: Context) = Settings.canDrawOverlays(c)
}
