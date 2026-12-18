package com.aurova.music.island

import android.content.Context
import android.content.SharedPreferences

/** Dynamic Island settings, stored on the device. */
object IslandPrefs {
    const val BLACK = 0; const val WHITE = 1; const val AUTO = 2
    const val BLUR = 3; const val CLEAR = 4; const val COVER = 5; const val GRADIENT = 6
    /** Ready-made looks: Night, Day, Dew, Crystal, Dusk. */
    val PRESET_STYLES = intArrayOf(BLACK, WHITE, BLUR, CLEAR, GRADIENT)
    /** Size presets: width x height in dp. */
    val SIZES = arrayOf(140 to 32, 180 to 36, 220 to 42, 260 to 48)

    fun prefs(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences("island", Context.MODE_PRIVATE)
    private fun i(c: Context, k: String, d: Int) = prefs(c).getInt(k, d)
    private fun b(c: Context, k: String, d: Boolean) = prefs(c).getBoolean(k, d)
    /** Goes up on every change, so the settings screen and its preview redraw straight away. */
    private val _version = kotlinx.coroutines.flow.MutableStateFlow(0)
    val version: kotlinx.coroutines.flow.StateFlow<Int> get() = _version

    fun putInt(c: Context, k: String, v: Int) { prefs(c).edit().putInt(k, v).apply(); _version.value++ }
    fun putBool(c: Context, k: String, v: Boolean) { prefs(c).edit().putBoolean(k, v).apply(); _version.value++ }

    fun enabled(c: Context) = b(c, "enabled", false)
    fun style(c: Context) = i(c, "style", BLUR)
    fun preset(c: Context) = i(c, "preset", 0)          // -1 = none
    fun width(c: Context) = i(c, "width", 180)
    fun height(c: Context) = i(c, "height", 36)
    /** 0..100; 100 = full capsule. */
    fun corner(c: Context) = i(c, "corner", 100)
    fun offsetX(c: Context) = i(c, "ox", 0)
    /** dp below the vertical centre of the status bar (can be negative). */
    fun offsetY(c: Context) = i(c, "oy", 0)
    fun hugTop(c: Context) = b(c, "hug", false)
    /** When hugging the top edge, the top corners curve out into the screen edge (Auvalys look). */
    fun flare(c: Context) = b(c, "flare", false)
    fun showCover(c: Context) = b(c, "cover", true)
    fun coverRound(c: Context) = i(c, "coverShape", 0) == 1   // 0 = square-ish, 1 = round
    fun text(c: Context) = i(c, "text", 0)                  // 0 none, 1 title
    fun eq(c: Context) = b(c, "eq", true)
    fun eqShape(c: Context) = i(c, "eqShape", 0)            // 0 bars, 1 wave, 2 dots
    fun eqColor(c: Context) = i(c, "eqColor", 0)            // 0 orange, 1 white, 2 from cover
    fun tap(c: Context) = i(c, "tap", 0)                    // 0 open card, 1 play/pause, 2 next
    fun hold(c: Context) = i(c, "hold", 0)                  // 0 move, 1 hide
    fun autoClose(c: Context) = i(c, "autoClose", 5)
    fun haptic(c: Context) = b(c, "haptic", true)
    fun chargePill(c: Context) = b(c, "chargePill", true)
    fun notifPill(c: Context) = b(c, "notifPill", false)
    fun batteryAlways(c: Context) = b(c, "batteryAlways", true)
    fun cardProgress(c: Context) = b(c, "cardProgress", true)
    fun cardControls(c: Context) = b(c, "cardControls", true)
    fun cardArtist(c: Context) = b(c, "cardArtist", true)
    /** Progress bar in the accent colour (the equaliser colour) instead of plain white. */
    fun accentBar(c: Context) = b(c, "accentBar", true)
    /** Show "Artist · Album" instead of only the artist. */
    fun showAlbum(c: Context) = b(c, "showAlbum", true)

    fun setEnabled(c: Context, v: Boolean) = putBool(c, "enabled", v)
    fun setSize(c: Context, idx: Int) { putInt(c, "width", SIZES[idx].first); putInt(c, "height", SIZES[idx].second) }
    fun sizeIndex(c: Context) = SIZES.indexOfFirst { it.first == width(c) && it.second == height(c) }
    fun reset(c: Context) { prefs(c).edit().clear().apply(); _version.value++ }
    /** True while the Island accessibility service is switched on (it hosts the island window). */
    @Suppress("UNUSED_PARAMETER")
    fun hasPermission(c: Context) = IslandAccessService.instance != null
    /** Briefly expand the island when a new song starts. */
    fun peek(c: Context) = b(c, "peek", false)

    /** Background and text colours (ARGB) for a style; [avg] is the cover's average colour. */
    fun palette(style: Int, dark: Boolean, avg: Int): Pair<Int, Int> {
        val shade = android.graphics.Color.rgb(
            (android.graphics.Color.red(avg) * 0.55f).toInt(), (android.graphics.Color.green(avg) * 0.55f).toInt(), (android.graphics.Color.blue(avg) * 0.55f).toInt(),
        )
        val white = 0xFFF2F2F7.toInt()
        return when (style) {
            WHITE -> white to 0xFF000000.toInt()
            AUTO -> if (dark) 0xFF000000.toInt() to 0xFFFFFFFF.toInt() else white to 0xFF000000.toInt()
            BLUR -> 0xE01C1C1E.toInt() to 0xFFFFFFFF.toInt()
            CLEAR -> 0x8C0A0A0C.toInt() to 0xFFFFFFFF.toInt()
            COVER, GRADIENT -> shade to 0xFFFFFFFF.toInt()
            else -> 0xFF000000.toInt() to 0xFFFFFFFF.toInt()
        }
    }
}
