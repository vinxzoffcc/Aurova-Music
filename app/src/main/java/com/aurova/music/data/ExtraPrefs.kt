package com.aurova.music.data

import android.content.Context

/** Small on/off options from Settings › Lainnya. Plain SharedPreferences so the service can read them too. */
object ExtraPrefs {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("aurova_extra", Context.MODE_PRIVATE)
    fun prefs(c: Context) = p(c)

    const val SKIP_SILENCE = "skipSilence"
    const val KEEP_AWAKE = "keepAwake"
    const val STREAK_HOME = "streakHome"
    const val STREAK_ANIM = "streakAnim"
    const val SHOW_TOTAL = "showTotalTime"
    const val SHOW_QUALITY = "showQuality"
    const val START_EMPTY = "startEmpty"
    const val PLAY_BTN = "playBtnStyle"
    const val PLAYER_COLOR = "playerColor"
    const val TRACK_ANIM = "trackAnim"
    const val LYRIC_LANG = "lyricLang"
    const val LYRIC_CACHE = "lyricCache"
    const val STREAK_STYLE = "streakStyle"

    fun skipSilence(c: Context) = p(c).getBoolean(SKIP_SILENCE, false)
    fun keepScreenOn(c: Context) = p(c).getBoolean(KEEP_AWAKE, false)
    fun set(c: Context, key: String, v: Boolean) { p(c).edit().putBoolean(key, v).apply(); Motion.load(c) }
    fun setFloat(c: Context, key: String, v: Float) { p(c).edit().putFloat(key, v).apply(); Motion.load(c) }
    fun bool(c: Context, key: String, def: Boolean) = p(c).getBoolean(key, def)
    fun float(c: Context, key: String, def: Float) = p(c).getFloat(key, def)
    fun int(c: Context, key: String, def: Int) = p(c).getInt(key, def)
    fun setInt(c: Context, key: String, v: Int) { p(c).edit().putInt(key, v).apply() }
}

/** Touch feel, read by every pressable in the app. */
object Motion {
    @Volatile var loaded = false
    @Volatile var ios = true
    @Volatile var haptic = false
    @Volatile var speed = 1f
    fun load(c: Context) {
        val p = ExtraPrefs.prefs(c)
        ios = p.getBoolean("iosMotion", true); haptic = p.getBoolean("haptics", false); speed = p.getFloat("motionSpeed", 1f)
        // 3D surround is an audio effect: push the saved value to the player's effects.
        val surround = p.getBoolean("surround3d", false)
        if (surround != com.aurova.music.playback.AudioFx.surround) {
            com.aurova.music.playback.AudioFx.surround = surround
            com.aurova.music.playback.AudioFx.onChanged?.invoke()
        }
        // Tone curve, bass and reverb (Settings › Suara and the Sound studio).
        com.aurova.music.playback.AudioFx.reverbLevel = p.getInt("reverbLevel", 0)
        com.aurova.music.playback.AudioFx.updateCurve(p.getFloat("curveX", 0f), p.getFloat("curveY", 0f), p.getFloat("bassDb", 0f))
        loaded = true
    }
}
