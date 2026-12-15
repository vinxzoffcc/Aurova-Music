package com.aurova.music

import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.aurova.music.playback.PlayerConnection
import com.aurova.music.ui.navigation.AppScaffold
import com.aurova.music.ui.theme.AurovaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var playerConnection: PlayerConnection

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** A notification (new release) asked to open an album or single. */
    private fun handleIntent(intent: android.content.Intent?) {
        if (intent?.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
            val query = intent.getStringExtra(android.app.SearchManager.QUERY).orEmpty().trim()
            // An empty query ("play some music") resumes what you were listening to.
            if (query.isEmpty()) playerConnection.togglePlayPause().also { intent.action = null; return }
            playerConnection.playFromQuery(query)
            intent.action = null
            return
        }
        intent?.getStringExtra(com.aurova.music.data.Shortcuts.EXTRA_ACTION)?.let { action ->
            when (action) {
                com.aurova.music.data.Shortcuts.SEARCH ->
                    com.aurova.music.ui.navigation.PendingNav.openSearch.value = true
                com.aurova.music.data.Shortcuts.SHUFFLE_FAVORITES -> playerConnection.shuffleFavorites()
                com.aurova.music.data.Shortcuts.OFFLINE_MIX -> playerConnection.playOfflineMix()
            }
            intent.removeExtra(com.aurova.music.data.Shortcuts.EXTRA_ACTION)
        }
        intent?.data?.takeIf { it.scheme == "aurova" && it.host == "spotify" }?.let { u ->
            val code = u.getQueryParameter("code")
            intent.data = null
            if (code != null) kotlinx.coroutines.MainScope().let { sc -> sc.launch {
                val ok = com.aurova.music.data.SpotifyAuth.finish(this@MainActivity, code)
                android.widget.Toast.makeText(this@MainActivity, if (ok) com.aurova.music.ui.theme.tr("Spotify connected", "Spotify tersambung") else com.aurova.music.ui.theme.tr("Spotify sign-in failed", "Masuk Spotify gagal"), android.widget.Toast.LENGTH_LONG).show()
                if (ok) com.aurova.music.ui.navigation.PendingNav.spotifyImport.value = true
            } }
            return
        }
        intent?.data?.toString()?.let { link ->
            com.aurova.music.data.RoomLink.parse(link)?.let { code ->
                com.aurova.music.ui.navigation.PendingNav.room.value = code
                intent.data = null
            }
        }
        intent?.getStringExtra(EXTRA_OPEN_COLLECTION)?.let {
            com.aurova.music.ui.navigation.PendingNav.collection.value = it
            intent.removeExtra(EXTRA_OPEN_COLLECTION)
        }
        if (intent?.getBooleanExtra(EXTRA_SHOW_UPDATE, false) == true) {
            // Opened from the "Update available" notification: let the sheet show again.
            com.aurova.music.data.AppUpdater.requestPrompt()
            intent.removeExtra(EXTRA_SHOW_UPDATE)
        }
    }

    companion object {
        const val EXTRA_OPEN_COLLECTION = "open_collection"
        const val EXTRA_SHOW_UPDATE = "show_update"
    }

    private val refreshListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "highRefresh") applyRefreshRate()
    }

    /** Asks the screen for its highest refresh rate (same resolution) so scrolling and animation stay smooth on 90/120 Hz panels. */
    private fun applyRefreshRate() {
        runCatching {
            val on = com.aurova.music.data.ExtraPrefs.bool(this, "highRefresh", true)
            @Suppress("DEPRECATION") val d = windowManager.defaultDisplay
            val cur = d.mode
            val best = d.supportedModes
                .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate }
            val lp = window.attributes
            lp.preferredDisplayModeId = if (on && best != null) best.modeId else 0
            window.attributes = lp
        }
    }

    override fun onResume() {
        super.onResume()
        applyRefreshRate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        com.aurova.music.data.LocalPlaylists.init(this)
        com.aurova.music.data.ExtraPrefs.prefs(this).registerOnSharedPreferenceChangeListener(refreshListener)
        playerConnection.initialize()
        handleIntent(intent)
        // Keep the system splash (icon on black) up until the in-app launch screen has drawn,
        // so there's no empty black frame between the two.
        if (savedInstanceState == null) {
            val content = findViewById<android.view.View>(android.R.id.content)
            content.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    if (!com.aurova.music.ui.launch.Startup.overlayDrawn) return false
                    content.viewTreeObserver.removeOnPreDrawListener(this)
                    return true
                }
            })
        }

        setContent {
            val accentIndex by playerConnection.settings.accent.collectAsStateWithLifecycle()
            val refraction by playerConnection.settings.glassRefraction.collectAsStateWithLifecycle()
            val fromArtwork = accentIndex == com.aurova.music.ui.theme.ACCENT_ARTWORK
            val playing by playerConnection.current.collectAsStateWithLifecycle()
            val artAccent = com.aurova.music.ui.theme.rememberArtworkAccent(if (fromArtwork) playing?.thumbnailUrl else null)
            AurovaTheme(
                accent = if (fromArtwork) artAccent
                    else com.aurova.music.ui.theme.AccentPalette.getOrNull(accentIndex)?.second
                        ?: com.aurova.music.ui.theme.AppleRed,
                glassRefraction = refraction,
            ) {
                // Ask for notification permission (Android 13+) so the media
                // notification can show.
                val launcher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { /* ignore result */ }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                // Look for a newer Aurova on each launch; the update sheet appears if there is one.
                LaunchedEffect(Unit) {
                    com.aurova.music.data.AppUpdater.check(this@MainActivity, notify = false)
                }

                // The launch screen covers the app until it has connected and loaded Home.
                var launching by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(true) }
                androidx.compose.foundation.layout.Box {
                    AppScaffold(connection = playerConnection)
                    if (launching) com.aurova.music.ui.launch.LaunchOverlay(onFinished = { launching = false })
                }
            }
        }
    }
}
