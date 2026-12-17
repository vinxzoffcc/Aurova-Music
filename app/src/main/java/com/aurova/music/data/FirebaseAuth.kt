package com.aurova.music.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Firebase Auth lewat REST (tanpa plugin Gradle).
 * Google ID token ditukar jadi Firebase ID token, lalu dipakai di setiap request RTDB (?auth=).
 * API key ini publik, bukan rahasia. Keamanan ada di aturan database.
 */
object FirebaseAuth {
    private const val API_KEY = "AIzaSyCL-sZNFUqtV-iaBVrT7PZwIzDF3Kvay48"
    private const val PREFS = "firebase_auth"
    private const val K_UID = "uid"
    private const val K_ID = "id_token"
    private const val K_REFRESH = "refresh_token"
    private const val K_EXP = "expires_at"
    private const val K_EMAIL = "email"

    data class Session(val uid: String, val email: String, val idToken: String, val refreshToken: String, val expiresAt: Long)

    private var appCtx: Context? = null

    /** Dipanggil sekali dari App.onCreate. */
    fun init(c: Context) {
        appCtx = c.applicationContext
    }

    /** Tambah ?auth=TOKEN ke URL database. Kalau belum login, URL dikembalikan apa adanya. */
    fun authUrl(url: String): String {
        val c = appCtx ?: return url
        if (!url.startsWith(ChatRepo.DB)) return url
        val token = runBlocking { validIdToken(c) } ?: return url
        val sep = if ('?' in url) '&' else '?'
        return url + sep + "auth=" + token
    }

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun current(c: Context): Session? = runCatching {
        val p = prefs(c)
        val uid = p.getString(K_UID, null) ?: return null
        Session(
            uid = uid,
            email = p.getString(K_EMAIL, "") ?: "",
            idToken = p.getString(K_ID, "") ?: "",
            refreshToken = p.getString(K_REFRESH, "") ?: "",
            expiresAt = p.getLong(K_EXP, 0L),
        )
    }.getOrNull()

    fun uid(c: Context): String? = current(c)?.uid

    /** Context aplikasi, kalau sudah di-init. */
    fun appContext(): android.content.Context? = appCtx

    /** UID akun yang sedang login, dipakai dari thread mana pun setelah init(). */
    fun cachedUid(): String? = appCtx?.let { uid(it) }

    fun signOut(c: Context) {
        prefs(c).edit().clear().apply()
    }

    /** Tukar Google ID token ke sesi Firebase. Dipanggil setelah GoogleLogin.signIn berhasil. */
    suspend fun signInWithGoogle(c: Context, googleIdToken: String, email: String): Result<Session> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("postBody", "id_token=$googleIdToken&providerId=google.com")
                    .put("requestUri", "http://localhost")
                    .put("returnIdpCredential", true)
                    .put("returnSecureToken", true)
                val json = post(
                    "https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$API_KEY",
                    body.toString(),
                )
                val s = Session(
                    uid = json.getString("localId"),
                    email = email,
                    idToken = json.getString("idToken"),
                    refreshToken = json.getString("refreshToken"),
                    expiresAt = System.currentTimeMillis() + json.optString("expiresIn", "3600").toLong() * 1000L,
                )
                save(c, s)
                s
            }
        }

    /** Token yang masih berlaku. Kalau hampir habis, otomatis diperbarui. Null = belum login. */
    suspend fun validIdToken(c: Context): String? = withContext(Dispatchers.IO) {
        val s = current(c) ?: return@withContext null
        if (System.currentTimeMillis() < s.expiresAt - 60_000L) return@withContext s.idToken
        runCatching {
            val json = post(
                "https://securetoken.googleapis.com/v1/token?key=$API_KEY",
                "grant_type=refresh_token&refresh_token=${s.refreshToken}",
                form = true,
            )
            val fresh = s.copy(
                idToken = json.getString("id_token"),
                refreshToken = json.getString("refresh_token"),
                expiresAt = System.currentTimeMillis() + json.optString("expires_in", "3600").toLong() * 1000L,
            )
            save(c, fresh)
            fresh.idToken
        }.getOrNull()
    }

    private fun save(c: Context, s: Session) {
        prefs(c).edit()
            .putString(K_UID, s.uid)
            .putString(K_EMAIL, s.email)
            .putString(K_ID, s.idToken)
            .putString(K_REFRESH, s.refreshToken)
            .putLong(K_EXP, s.expiresAt)
            .apply()
    }

    private fun post(url: String, body: String, form: Boolean = false): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 15_000
            c.readTimeout = 15_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", if (form) "application/x-www-form-urlencoded" else "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            check(code in 200..299) { "Firebase auth $code: $text" }
            return JSONObject(text)
        } finally {
            c.disconnect()
        }
    }
}
