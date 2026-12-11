package com.aurova.music.data

import android.content.Context

/** Days in a row you opened Aurova. Stored on the device. */
object Streak {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("streak", Context.MODE_PRIVATE)
    private fun today() = System.currentTimeMillis().let { (it + java.util.TimeZone.getDefault().getOffset(it)) / 86_400_000L }

    /** Call once per app start. Returns the current streak length. */
    fun touch(c: Context): Int {
        val p = prefs(c); val t = today(); val last = p.getLong("last", 0L); var n = p.getInt("count", 0)
        if (last != t) {
            n = if (last == t - 1) n + 1 else 1
            val days = (p.getString("days", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.filter { it > t - 30 } + t
            p.edit().putLong("last", t).putInt("count", n).putString("days", days.joinToString(",")).apply()
        }
        return n.coerceAtLeast(1)
    }

    fun count(c: Context) = prefs(c).getInt("count", 1).coerceAtLeast(1)

    /** For the last 7 days (oldest first): true if you opened the app that day. */
    fun week(c: Context): List<Boolean> {
        val t = today()
        val days = (prefs(c).getString("days", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.toSet()
        return (6 downTo 0).map { (t - it) in days }
    }
}
