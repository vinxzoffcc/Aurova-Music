package com.aurova.music.data

import android.content.Context
import java.time.LocalDate

/** Listening streak: how many days in a row the user played music (a day counts after ~20 s of playback). */
object Streak {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("aurova_streak", Context.MODE_PRIVATE)

    private fun days(c: Context): MutableSet<Long> =
        (p(c).getString("days", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.toMutableSet()

    fun mark(c: Context) {
        val today = LocalDate.now().toEpochDay()
        val d = days(c)
        if (today in d) return
        d.add(today)
        val keep = d.filter { it > today - 400 }.sorted()
        p(c).edit().putString("days", keep.joinToString(",")).apply()
    }

    /** Streak ending today; if today has no listening yet, the streak ending yesterday is still alive. */
    fun current(c: Context): Int {
        val d = days(c); val today = LocalDate.now().toEpochDay()
        var day = if (today in d) today else today - 1
        var n = 0
        while (day in d) { n++; day-- }
        return n
    }

    fun best(c: Context): Int {
        val d = days(c).sorted(); var best = 0; var run = 0; var prev = Long.MIN_VALUE
        for (x in d) { run = if (x == prev + 1) run + 1 else 1; if (run > best) best = run; prev = x }
        return best
    }

    /** Last 7 days (oldest first): true = listened. */
    fun week(c: Context): List<Pair<String, Boolean>> {
        val d = days(c); val today = LocalDate.now()
        return (6 downTo 0).map { i ->
            val day = today.minusDays(i.toLong())
            day.dayOfWeek.name.take(1) to (day.toEpochDay() in d)
        }
    }

    /** Compatibility: older callers. */
    fun count(c: Context) = current(c)
    fun touch(@Suppress("UNUSED_PARAMETER") c: Context) {}
    fun weekFlags(c: Context): List<Boolean> = week(c).map { it.second }

    /** Total distinct days with music. */
    fun totalDays(c: Context) = days(c).size

    fun listenedToday(c: Context) = LocalDate.now().toEpochDay() in days(c)
}
