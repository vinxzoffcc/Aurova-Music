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
        p(c).getString("name", null)?.takeIf { it.isNotBlank() } ?: claimedUsername(c) ?: googleName(c) ?: account?.name ?: "Aurova"

    /** Canonical form of a username: lowercase letters, digits and "_" only (dots are display-only). */
    fun canon(v: String) = v.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }

    /** The username this install has claimed online, or null while the chat sign-up has not been done. */
    fun claimed(c: Context): String? = p(c).getString("claimed", null)?.takeIf { it.isNotBlank() }
    fun claimedUsername(c: Context): String? = if (claimed(c) == null) null else p(c).getString("username", null)?.takeIf { it.isNotBlank() }

    /** Stable chat id, fixed at the first claim ("u_" + name), so renaming later never changes it. */
    fun uid(c: Context): String? = p(c).getString("uid", null)?.takeIf { it.isNotBlank() }

    fun setClaim(c: Context, username: String) {
        val e = p(c).edit()
        val canon = canon(username)
        e.putString("claimed", canon).putString("username", username.lowercase().take(24))
        if (uid(c) == null) e.putString("uid", "u_$canon")
        e.apply()
    }

    fun username(c: Context, account: AccountInfo?, uid: String): String =
        p(c).getString("username", null)?.takeIf { it.isNotBlank() }
            ?: account?.handle?.lowercase()?.filter { it.isLetterOrDigit() || it == '_' || it == '.' }?.takeIf { it.isNotBlank() }
            ?: googleEmail(c)?.substringBefore('@')?.lowercase()?.filter { it.isLetterOrDigit() || it == '_' || it == '.' }?.takeIf { it.isNotBlank() }
            ?: ("user" + uid.takeLast(4))

    /** The key my online data is saved under: the claimed username, else the Google email in canon form (so a new phone can rebuild it by typing the email). */
    fun identity(c: Context): String? = claimed(c) ?: googleEmail(c)?.let { canon(it) }?.takeIf { it.length >= 3 }

    /** A photo picked in the app (small data: picture), else the Google account photo. */
    fun photo(c: Context, account: AccountInfo?): String? =
        p(c).getString("photo", null)?.takeIf { it.isNotBlank() } ?: googlePhoto(c) ?: account?.photoUrl

    fun hasCustomPhoto(c: Context) = !p(c).getString("photo", null).isNullOrBlank()
    fun showStats(c: Context) = p(c).getBoolean("stats", true)
    fun joined(c: Context): Long {
        val sp = p(c)
        val j = sp.getLong("joined", 0L)
        if (j > 0) return j
        return System.currentTimeMillis().also { sp.edit().putLong("joined", it).apply() }
    }

    fun setGoogle(c: Context, email: String, name: String, photo: String?) {
        val e = p(c).edit()
        e.putString("gEmail", email).putString("gName", name).putString("gPhoto", photo)
        // The Google account is the chat identity: a stable id, fixed the first time, so the same account keeps the same profile on a new phone.
        if (uid(c) == null) e.putString("uid", "g_" + canon(email.substringBefore('@')).take(20))
        e.apply()
    }
    fun googleEmail(c: Context): String? = p(c).getString("gEmail", null)?.takeIf { it.isNotBlank() }
    fun googlePhoto(c: Context): String? = p(c).getString("gPhoto", null)?.takeIf { it.isNotBlank() }
    fun googleName(c: Context): String? = p(c).getString("gName", null)?.takeIf { it.isNotBlank() }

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
