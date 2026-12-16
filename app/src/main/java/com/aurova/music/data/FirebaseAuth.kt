package com.aurova.music.data

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Firebase sign-in over plain HTTP (no SDK): turns the Google ID token into a Firebase session,
 * so database rules can check who is reading or writing.
 */
object FirebaseAuth {
    const val API_KEY = "AIzaSyCL-sZNFUqtV-iaBVrT7PZwIzDF3Kvay48"

    @Volatile private var app: Context? = null
    @Volatile private var idToken: String? = null
    @Volatile private var expiresAt = 0L

    fun attach(c: Context) {
        app = c.applicationContext
    }

    private fun prefs() = app?.getSharedPreferences("firebase_auth", Context.MODE_PRIVATE)

    /** Firebase uid of the signed-in Google account, or null when not signed in. */
    fun uid(): String? = prefs()?.getString("uid", null)

    /** Exchanges a Google ID token for a Firebase session and remembers it. */
    fun signIn(googleIdToken: String): Result<Unit> = runCatching {
        val body = JSONObject()
            .put("postBody", "id_token=$googleIdToken&providerId=google.com")
            .put("requestUri", "http://localhost")
            .put("returnSecureToken", true)
            .toString()
        val o = call("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=$API_KEY", "application/json", body)
        remember(o.getString("idToken"), o.getString("refreshToken"), o.getString("localId"), o.optString("expiresIn", "3600").toLong())
    }

    /** Token for database requests, refreshed when close to expiry. Null when not signed in. */
    fun token(): String? {
        val now = System.currentTimeMillis()
        idToken?.let { if (now < expiresAt - 60_000L) return it }
        val refresh = prefs()?.getString("refresh", null) ?: return idToken
        val form = "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refresh, "UTF-8")
        val o = runCatching { call("https://securetoken.googleapis.com/v1/token?key=$API_KEY", "application/x-www-form-urlencoded", form) }.getOrNull()
            ?: return idToken
        remember(o.getString("id_token"), o.getString("refresh_token"), o.getString("user_id"), o.optString("expires_in", "3600").toLong())
        return idToken
    }

    private fun remember(token: String, refresh: String, localId: String, expiresIn: Long) {
        idToken = token
        expiresAt = System.currentTimeMillis() + expiresIn * 1000L
        prefs()?.edit()?.putString("refresh", refresh)?.putString("uid", localId)?.apply()
    }

    private fun call(url: String, contentType: String, body: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", contentType)
            conn.outputStream.use { it.write(body.toByteArray()) }
            if (conn.responseCode !in 200..299) error("Firebase HTTP ${conn.responseCode}")
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }
}
