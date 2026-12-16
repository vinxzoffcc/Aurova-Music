package com.aurova.music.data

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Fill WEB_CLIENT_ID (public, not a secret) to turn on the "Pilih akun" Google sheet. Empty = the step is skipped. */
object GoogleConfig {
    const val WEB_CLIENT_ID = "55502035163-ohs1c2j2nfa3lrd87opto86htc96figq.apps.googleusercontent.com"
}

data class GoogleUser(val email: String, val name: String, val photo: String?)

object GoogleLogin {
    fun available() = GoogleConfig.WEB_CLIENT_ID.isNotBlank()

    /** Shows Google's own account chooser sheet; no email or password is typed in the app. */
    suspend fun signIn(activity: Activity): Result<GoogleUser> = runCatching {
        val manager = CredentialManager.create(activity)
        val option = GetSignInWithGoogleOption.Builder(GoogleConfig.WEB_CLIENT_ID).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = manager.getCredential(activity, request).credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val g = GoogleIdTokenCredential.createFrom(cred.data)
            // Give the database a Firebase session for this account before we report success.
            FirebaseAuth.attach(activity.applicationContext)
            FirebaseAuth.signIn(g.idToken).getOrThrow()
            GoogleUser(g.id, g.displayName ?: g.id.substringBefore('@'), g.profilePictureUri?.toString())
        } else error("Unsupported credential")
    }
}
