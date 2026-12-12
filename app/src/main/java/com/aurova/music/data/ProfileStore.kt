package com.aurova.music.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.enes.innertube.models.AccountInfo
import java.io.ByteArrayOutputStream

/** The user's own chat profile (name, username, photo, privacy), kept on the phone and mirrored online. */
object ProfileStore {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("profile", Context.MODE_PRIVATE)

    fun name(c: Context, account: AccountInfo?): String =
        p(c).getString("name", null)?.takeIf { it.isNotBlank() } ?: account?.name ?: "Aurova"

    fun username(c: Context, account: AccountInfo?, uid: String): String =
        p(c).getString("username", null)?.takeIf { it.isNotBlank() }
            ?: account?.handle?.lowercase()?.filter { it.isLetterOrDigit() || it == '_' || it == '.' }?.takeIf { it.isNotBlank() }
            ?: ("user" + uid.takeLast(4))

    /** A photo picked in the app (small data: picture), else the Google account photo. */
    fun photo(c: Context, account: AccountInfo?): String? =
        p(c).getString("photo", null)?.takeIf { it.isNotBlank() } ?: account?.photoUrl

    fun hasCustomPhoto(c: Context) = !p(c).getString("photo", null).isNullOrBlank()
    fun showStats(c: Context) = p(c).getBoolean("stats", true)
    fun joined(c: Context): Long {
        val sp = p(c)
        val j = sp.getLong("joined", 0L)
        if (j > 0) return j
        return System.currentTimeMillis().also { sp.edit().putLong("joined", it).apply() }
    }

    fun setName(c: Context, v: String) = p(c).edit().putString("name", v.trim().take(32)).apply()
    fun setUsername(c: Context, v: String) =
        p(c).edit().putString("username", v.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(24)).apply()
    fun setPhoto(c: Context, v: String?) = p(c).edit().putString("photo", v).apply()
    fun setShowStats(c: Context, v: Boolean) = p(c).edit().putBoolean("stats", v).apply()
    fun clear(c: Context) = p(c).edit().clear().apply()

    /** Everything others see about me, with fresh numbers from this phone. */
    fun mine(c: Context, uid: String, account: AccountInfo?, library: LibraryStore): UserProfile {
        val month = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
        val thisMonth = library.listening.value[month].orEmpty()
        val minutes = (thisMonth.values.sum() / 60_000L).toInt()
        val top = thisMonth.entries.sortedByDescending { it.value }.take(8).mapNotNull { e ->
            library.songFor(e.key)?.let { TopSong(it.title, it.artists, it.thumbnailUrl) }
        }
        return UserProfile(
            uid, name(c, account), username(c, account, uid), photo(c, account), joined(c),
            showStats(c), Streak.count(c), minutes, library.playCounts.value.values.sum(), top,
        )
    }

    /** Square-crops a picked picture to 160 px and returns it as a small data: string (about 6 KB). */
    fun avatarFromUri(c: Context, uri: Uri): String? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        var sample = 1
        while (opts.outWidth / (sample * 2) >= 400 && opts.outHeight / (sample * 2) >= 400) sample *= 2
        val src = c.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val small = Bitmap.createScaledBitmap(square, 160, 160, true)
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 80, out)
        "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}
