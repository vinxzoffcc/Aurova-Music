package com.aurova.music.island

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.Player
import com.aurova.music.R
import com.aurova.music.playback.LockScreenLyrics
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * System-wide "Dynamic Island": a capsule at the top of the screen, drawn over other apps
 * while music plays (never over Aurova itself). Tap/hold/swipe behaviour is configurable.
 */
class IslandOverlay(private val app: Application, private val player: Player) {
    /** The island lives in the accessibility service's window manager (TYPE_ACCESSIBILITY_OVERLAY). */
    private val wm: WindowManager
        get() = (IslandAccessService.instance as Context? ?: app).getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var frame: FrameLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private var expanded = false
    /** True when the card opened by itself (new song). Controls stay hidden until the island is tapped. */
    private var peeking = false
    private var controlsView: View? = null
    private var timesView: View? = null
    /** A cover arrived while the card was open: rebuild once it folds back. */
    private var pendingRebuild = false
    private var startedActivities = 0
    private var cover: Bitmap? = null
    private var coverUrl: String? = null
    private var hiddenFor: String? = null
    private var chargeView: View? = null
    private var batteryView: TextView? = null
    private val batteryRx = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: android.content.Intent) { updateBattery(intent) }
    }

    /** Battery percent that sits beside the island all the time (like iOS), if the user keeps it on. */
    private fun syncBattery() {
        // Only while a song is loaded, so it doesn't sit in the status bar all day.
        val want = false // battery % removed from the island
        if (!want) { removeBattery(); return }
        if (batteryView != null) return
        // Plain text in the status bar, just left of the battery icon, like iOS.
        val tv = TextView(app).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.END; x = dp(64); y = dp(7) }
        if (runCatching { wm.addView(tv, params) }.isSuccess) {
            batteryView = tv
            app.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))?.let { updateBattery(it) }
            runCatching { app.registerReceiver(batteryRx, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) }
        }
    }

    private fun updateBattery(i: android.content.Intent) {
        val tv = batteryView ?: return
        val l = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
        val sc = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (l < 0) return
        val status = i.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
        val charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING || status == android.os.BatteryManager.BATTERY_STATUS_FULL
        tv.text = (if (charging) "⚡ " else "") + "${l * 100 / sc}%"
    }

    private fun removeBattery() {
        val v = batteryView ?: return
        batteryView = null
        runCatching { app.unregisterReceiver(batteryRx) }
        runCatching { wm.removeView(v) }
    }

    /** Plugging or unplugging the charger: a small pill under the island for a moment. */
    private val power = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: android.content.Intent) {
            when (intent.action) {
                android.content.Intent.ACTION_POWER_CONNECTED -> flashCharge(true)
                android.content.Intent.ACTION_POWER_DISCONNECTED -> flashCharge(false)
            }
        }
    }

    private fun flashCharge(plugged: Boolean) {
        return // info cas dihapus
        val level = app.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
            ?.let { i -> val l = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1); val sc = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100); if (l < 0) -1 else l * 100 / sc.coerceAtLeast(1) } ?: -1
        val text = if (plugged) (if (level >= 0) "Sedang di-cas · $level%" else "Sedang di-cas") else "Charger dicabut"
        showPill(text)
    }

    /** Shows [text] in a small glass pill under the island for a moment. */
    fun showPill(text: String) {
        if (!IslandPrefs.hasPermission(app)) return
        removeCharge()
        val pill = TextView(app).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = GradientDrawable().apply { cornerRadius = dpf(40f); setColor(Color.argb(200, 20, 20, 24)); setStroke(dp(1), Color.argb(90, 255, 255, 255)) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = baseY() + capsuleH() + dp(10) }
        runCatching { wm.addView(pill, params) }.onSuccess { chargeView = pill; main.postDelayed({ removeCharge() }, 2600L) }
    }

    private var bannerView: View? = null

    /**
     * The island itself grows into a notification: the capsule window stretches from its own size
     * to a wide card (same spot, same glass), shows the app icon and text, then shrinks back.
     */
    private fun showBanner(b: IslandNotifs.Banner) {
        if (!IslandPrefs.hasPermission(app)) return
        if (!player.isPlaying) return
        removeBanner()
        val startW = capsuleW()
        val startH = capsuleH()
        val endW = dp(260).coerceAtMost((cardW() * 0.9f).toInt())
        val endH = dp(50)
        val bg = GradientDrawable().apply {
            setColor(Color.argb(240, 22, 22, 26))
            setStroke(dp(1), Color.argb(60, 255, 255, 255))
            cornerRadius = dpf(startH / 2f)
        }
        val content = LinearLayout(app).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(16), dp(8))
            alpha = 0f
            val icon = ImageView(app).apply {
                setImageDrawable(runCatching { app.packageManager.getApplicationIcon(b.pkg) }.getOrNull())
            }
            addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))
            val col = LinearLayout(app).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
            if (b.app != b.title) col.addView(TextView(app).apply {
                text = b.app; setTextColor(Color.argb(150, 255, 255, 255)); textSize = 11f
                typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            })
            col.addView(TextView(app).apply {
                text = b.title; setTextColor(Color.WHITE); textSize = 15f
                typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            })
            if (b.text.isNotBlank()) col.addView(TextView(app).apply {
                text = b.text; setTextColor(Color.argb(200, 255, 255, 255)); textSize = 13f
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            })
            addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
        val container = FrameLayout(app).apply {
            background = bg
            clipToOutline = true
            addView(content, FrameLayout.LayoutParams(-1, -1))
        }
        val main0 = lp
        val params = WindowManager.LayoutParams(
            startW, startH,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = main0?.gravity ?: (Gravity.TOP or Gravity.CENTER_HORIZONTAL)
            x = main0?.x ?: 0
            y = main0?.y ?: baseY()
        }
        fun morph(toExpanded: Boolean, onEnd: () -> Unit) {
            val from = if (toExpanded) 0f else 1f
            val to = if (toExpanded) 1f else 0f
            ValueAnimator.ofFloat(from, to).apply {
                duration = if (toExpanded) 420L else 300L
                interpolator = OvershootInterpolator(if (toExpanded) 0.5f else 0f)
                addUpdateListener { v ->
                    val f = v.animatedValue as Float
                    params.width = (startW + (endW - startW) * f).toInt().coerceAtLeast(1)
                    params.height = (startH + (endH - startH) * f).toInt().coerceAtLeast(1)
                    bg.cornerRadius = (params.height / 2f).coerceAtMost(dpf(34f))
                    content.alpha = ((f - 0.55f) / 0.45f).coerceIn(0f, 1f)
                    runCatching { wm.updateViewLayout(container, params) }
                }
                addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) { onEnd() }
                })
                start()
            }
        }
        if (runCatching { wm.addView(container, params) }.isSuccess) {
            // The banner takes the island's place, so the island itself steps aside while it shows.
            root?.visibility = View.INVISIBLE
            bannerView = container
            morph(true) {}
            main.postDelayed({ morph(false) { removeBanner() } }, 4500L)
        }
    }

    private fun removeBanner() {
        val v = bannerView ?: return
        bannerView = null
        runCatching { wm.removeView(v) }
        root?.visibility = View.VISIBLE
    }

    private fun removeCharge() {
        val v = chargeView ?: return
        chargeView = null
        runCatching { wm.removeView(v) }
    }

    private var capsuleRow: LinearLayout? = null
    private var smallArt: ImageView? = null
    private var bigArt: ImageView? = null
    private var smallTitle: TextView? = null
    private var cardTitle: TextView? = null
    private var cardArtist: TextView? = null
    private var cardLyric: TextView? = null
    private var lyricsOn = false
    private var actRow: LinearLayout? = null
    private var timeNow: TextView? = null
    private var timeLeft: TextView? = null
    private var cardEq: EqView? = null
    private var progress: ProgressBar? = null
    private var seeking = false   // true while the finger is on the card's progress bar
    private var playBtn: ImageView? = null
    private var eq: EqView? = null
    private var card: LinearLayout? = null

    private fun dp(v: Int) = (v * app.resources.displayMetrics.density).toInt()
    private fun dpf(v: Float) = v * app.resources.displayMetrics.density

    private val rebuildRun = Runnable { refresh(rebuild = true) }
    // Debounced: the settings screen answers the tap first, the real island follows a beat later.
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        // Moving the island (arrows / slider) lands at once, no need to leave and come back.
        if (key == "ox" || key == "oy") { main.post { placeNow() }; return@OnSharedPreferenceChangeListener }
        main.removeCallbacks(rebuildRun); main.postDelayed(rebuildRun, 350)
    }
    private fun placeNow() {
        val p = lp ?: return
        val v = root ?: return
        p.x = dp(IslandPrefs.offsetX(app)); p.y = baseY() + dp(IslandPrefs.offsetY(app))
        runCatching { wm.updateViewLayout(v, p) }
    }
    private fun fmt(ms: Long): String { val t = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(t / 60, t % 60) }
    private val ticker = object : Runnable {
        override fun run() {
            if (expanded) {
                val d = player.duration
                if (d > 0) {
                    if (!seeking) progress?.progress = (player.currentPosition * 1000 / d).toInt()
                    timeNow?.text = fmt(player.currentPosition); timeLeft?.text = "-" + fmt(d - player.currentPosition)
                }
                val line = LockScreenLyrics.latest?.removePrefix("♪")?.trim()
                cardLyric?.let { it.text = line ?: ""; it.visibility = if (line.isNullOrBlank() || !lyricsOn) View.GONE else View.VISIBLE; resizeCard() }
            }
            main.postDelayed(this, 400)
        }
    }
    private val collapse = Runnable { setExpanded(false) }
    /** New song: the island opens for a moment, like the real thing, then folds back. */
    private val peekRun = Runnable {
        if (frame != null && !expanded && player.isPlaying) {
            peeking = true; hideForPeek()
            setExpanded(true)
            main.removeCallbacks(collapse); main.postDelayed(collapse, 3500)
        }
    }
    private val playerListener = object : Player.Listener {
        override fun onEvents(p: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) { hiddenFor = null; if (IslandPrefs.peek(app)) main.postDelayed(peekRun, 700) }
            main.post { refresh() }
        }
    }

    fun start() {
        player.addListener(playerListener)
        syncBattery()
        runCatching {
            app.registerReceiver(power, android.content.IntentFilter().apply {
                addAction(android.content.Intent.ACTION_POWER_CONNECTED)
                addAction(android.content.Intent.ACTION_POWER_DISCONNECTED)
            })
        }
        IslandPrefs.prefs(app).registerOnSharedPreferenceChangeListener(prefListener)
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) { startedActivities++; refresh() }
            override fun onActivityStopped(a: Activity) { startedActivities = (startedActivities - 1).coerceAtLeast(0); refresh() }
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        main.post(ticker)
        IslandAccessService.listener = { main.post { refresh(rebuild = true) } }
        refresh()
    }

    fun stop() {
        IslandAccessService.listener = null
        runCatching { app.unregisterReceiver(power) }
        removeBanner()
        removeBattery()
        removeCharge()
        player.removeListener(playerListener)
        IslandPrefs.prefs(app).unregisterOnSharedPreferenceChangeListener(prefListener)
        main.removeCallbacksAndMessages(null)
        remove()
    }

    private fun basicShow() =
        IslandPrefs.enabled(app) && IslandPrefs.hasPermission(app) && startedActivities == 0 &&
            player.currentMediaItem != null && player.currentMediaItem?.mediaId != hiddenFor

    private var leaving = false
    private var exitPending = false
    private val exitRun = Runnable {
        exitPending = false
        val active = player.isPlaying || player.playbackState == Player.STATE_BUFFERING
        if (!active && !expanded) animateOut()
    }

    private fun cancelExit() {
        main.removeCallbacks(exitRun); exitPending = false
        if (leaving) {
            leaving = false
            frame?.let { it.animate().cancel(); it.alpha = 1f; it.scaleX = 1f; it.scaleY = 1f; it.translationY = 0f }
        }
    }

    /** Paused: the island lingers a moment, then shrinks away and fades out. */
    private fun animateOut() {
        val f = frame ?: return remove()
        leaving = true
        f.animate().scaleX(0.35f).scaleY(0.35f).alpha(0f).translationY(-dpf(10f)).setDuration(340)
            .setInterpolator(android.view.animation.AccelerateInterpolator(1.3f))
            .withEndAction { if (leaving) { leaving = false; remove() } }.start()
    }

    private fun popIn() {
        val f = frame ?: return
        f.alpha = 0f; f.scaleX = 0.5f; f.scaleY = 0.5f
        f.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600).setInterpolator(SpringInterp(5f, 10f)).start()
    }

    private fun refresh(rebuild: Boolean = false) {
        syncBattery()
        if (!basicShow()) { cancelExit(); remove(); return }
        val active = player.isPlaying || player.playbackState == Player.STATE_BUFFERING
        if (!active && !expanded) {
            if (root != null && !exitPending && !leaving) { exitPending = true; main.postDelayed(exitRun, 1400) }
            return
        }
        cancelExit()
        if (root == null || rebuild) { remove(); add(); popIn() }
        bind()
    }

    private fun remove() {
        main.removeCallbacks(collapse)
        main.removeCallbacks(exitRun); exitPending = false; leaving = false
        root?.let { runCatching { wm.removeView(it) } }
        root = null; frame = null; expanded = false
    }

    private fun isDark() = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private fun avgColor() = cover?.let { Bitmap.createScaledBitmap(it, 1, 1, true).getPixel(0, 0) } ?: Color.BLACK
    private fun eqColor(fg: Int) = when (IslandPrefs.eqColor(app)) {
        1 -> Color.WHITE
        2 -> avgColor().let { c -> Color.rgb(minOf(255, Color.red(c) + 90), minOf(255, Color.green(c) + 90), minOf(255, Color.blue(c) + 90)) }
        else -> 0xFFFFB020.toInt()
    }

    private fun capsuleW() = dp(IslandPrefs.width(app))
    private fun capsuleH() = dp(IslandPrefs.height(app))
    private fun radiusFor(h: Int) = (h / 2f * IslandPrefs.corner(app) / 100f).coerceAtLeast(dpf(6f))
    /** Height the expanded card needs right now. The ⋯ row and the lyric line only take room while shown. */
    private fun measureCardH(): Int {
        val cd = card ?: return dp(120)
        cd.measure(View.MeasureSpec.makeMeasureSpec(cardW(), View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED)
        return cd.measuredHeight.coerceAtLeast(dp(60))
    }

    /** Snap the open card to its content height after a row or the lyric line appears or hides. */
    private fun resizeCard() {
        val f = frame ?: return
        if (!expanded) return
        f.layoutParams = FrameLayout.LayoutParams(cardW(), measureCardH())
    }

    private fun cardW() = minOf(app.resources.displayMetrics.widthPixels - dp(16), dp(420))

    private fun statusBarH(): Int {
        val id = app.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) app.resources.getDimensionPixelSize(id) else dp(28)
    }
    private fun baseY(): Int = if (IslandPrefs.hugTop(app)) dp(2) else ((statusBarH() - capsuleH()) / 2).coerceAtLeast(0)

    private fun add() {
        val style = IslandPrefs.style(app)
        val (bg, fg) = IslandPrefs.palette(style, isDark(), avgColor())
        val w = capsuleW(); val h = capsuleH()

        // Flares: only when hugging the top edge, and not with the gradient look.
        val flareOn = IslandPrefs.hugTop(app) && IslandPrefs.flare(app) && style != IslandPrefs.GRADIENT
        val fl = if (flareOn) minOf(dp(16), h / 2) else 0
        val f = FrameLayout(app)
        f.background = GradientDrawable().apply {
            cornerRadius = radiusFor(h)
            if (style == IslandPrefs.GRADIENT) { colors = intArrayOf(bg, Color.BLACK); orientation = GradientDrawable.Orientation.LEFT_RIGHT } else setColor(bg)
        }
        f.clipToOutline = true
        // frosted-glass rim: a hairline highlight, like a real glass edge
        val glass = style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR
        if (!glass) (f.background as GradientDrawable).setStroke(dp(1), Color.argb(100, 255, 255, 255))
        if (glass) {
            (f.background as GradientDrawable).setStroke(dp(1), Color.argb(180, 255, 255, 255))
            // glass sheen: a soft light across the top half, drawn over the content edge
            f.foreground = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(Color.argb(120, 255, 255, 255), Color.argb(0, 255, 255, 255))).apply { cornerRadius = radiusFor(h) }
        }
        if (flareOn) f.background = FlareCapsuleDrawable(bg, Color.argb(100, 255, 255, 255), radiusFor(h), fl.toFloat(), dp(1).toFloat())

        // ---- collapsed row: cover, (title), equalizer
        val artSize = h - dp(8)
        val sArt = ImageView(app).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = artBg() }
        val sTitle = TextView(app).apply { setTextColor(fg); textSize = 12f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; typeface = Typeface.DEFAULT_BOLD }
        val e = EqView(app).apply { shape = IslandPrefs.eqShape(app); color = eqColor(fg) }
        val row = LinearLayout(app).apply {
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(4), 0, dp(12), 0)
            if (IslandPrefs.showCover(app)) addView(sArt, LinearLayout.LayoutParams(artSize, artSize))
            val spacer = if (IslandPrefs.text(app) == 1) { sTitle } else View(app)
            addView(spacer, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8); marginEnd = dp(8) })
            if (IslandPrefs.eq(app)) addView(e, LinearLayout.LayoutParams((h * 0.62f).toInt(), (h * 0.5f).toInt()))
        }
        f.addView(row, FrameLayout.LayoutParams(-1, -1).apply { leftMargin = fl; rightMargin = fl })
        smallArt = sArt; smallTitle = sTitle; eq = e; capsuleRow = row

        // ---- expanded card (like the Auvalys card: cover, texts, equalizer, progress, controls)
        val soft = Color.argb(150, Color.red(fg), Color.green(fg), Color.blue(fg))
        val bArt = ImageView(app).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = GradientDrawable().apply { cornerRadius = dpf(14f); setColor(Color.DKGRAY) } }
        val cTitle = TextView(app).apply { setTextColor(fg); textSize = 16f; typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val cArtist = TextView(app).apply { setTextColor(soft); textSize = 13f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val cLyric = TextView(app).apply { setTextColor(fg); textSize = 16f; typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; visibility = View.GONE }
        val cEq = EqView(app).apply { shape = 0; color = soft }
        val tNow = TextView(app).apply { setTextColor(soft); textSize = 13f; text = "0:00" }
        val tLeft = TextView(app).apply { setTextColor(soft); textSize = 13f; text = "-0:00"; gravity = Gravity.END }
        // Seekable progress, like the player's bar: drag to jump, the times above update while dragging.
        val bar = android.widget.SeekBar(app).apply {
            max = 1000; progressTintList = android.content.res.ColorStateList.valueOf(if (IslandPrefs.accentBar(app)) eqColor(fg) else fg)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.argb(60, Color.red(fg), Color.green(fg), Color.blue(fg)))
            thumbTintList = android.content.res.ColorStateList.valueOf(fg)
            setPadding(dp(8), 0, dp(8), 0)
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar, p: Int, fromUser: Boolean) {
                    val d = player.duration
                    if (fromUser && d > 0) { timeNow?.text = fmt(p * d / 1000); timeLeft?.text = "-" + fmt(d - p * d / 1000) }
                }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar) { seeking = true }
                override fun onStopTrackingTouch(sb: android.widget.SeekBar) {
                    seeking = false
                    val d = player.duration
                    if (d > 0) player.seekTo(sb.progress * d / 1000L)
                }
            })
        }
        fun btn(res: Int, size: Int, onClick: () -> Unit) = ImageView(app).apply {
            setImageResource(res); setColorFilter(fg); scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(6), dp(6), dp(6), dp(6))
            setOnClickListener { onClick(); buzz(this); armCollapse() }
        } to size
        val (prev, ps) = btn(R.drawable.ic_isl_prev, 36) { player.seekToPreviousMediaItem() }
        val (play, pls) = btn(R.drawable.ic_isl_pause, 56) { if (player.isPlaying) player.pause() else player.play() }
        val (next, ns) = btn(R.drawable.ic_isl_next, 36) { player.seekToNextMediaItem() }
        fun openApp() { runCatching { app.packageManager.getLaunchIntentForPackage(app.packageName)?.let { i -> i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); app.startActivity(i) } } }
        // Lirik: show or hide the lyric line on the card.
        val lyr = ImageView(app).apply {
            setImageResource(R.drawable.ic_isl_lyrics); setColorFilter(if (lyricsOn) fg else soft); setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener {
                buzz(this)
                lyricsOn = !lyricsOn
                setColorFilter(if (lyricsOn) fg else soft)
                cardLyric?.let { t -> val l = LockScreenLyrics.latest?.removePrefix("♪")?.trim(); t.visibility = if (lyricsOn && !l.isNullOrBlank()) View.VISIBLE else View.GONE }
                armCollapse()
            }
        }
        // Atur lagu: open the app on the song's options.
        val atur = ImageView(app).apply {
            setImageResource(R.drawable.ic_isl_menu); setColorFilter(soft); setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener { buzz(this); actRow?.let { r -> r.visibility = if (r.visibility == View.VISIBLE) View.GONE else View.VISIBLE }; resizeCard(); armCollapse() }
        }
        // Inline song options (under the controls): repeat, shuffle, speed.
        fun pill(label: String, onTap: (TextView) -> Unit): TextView = TextView(app).apply {
            text = label; setTextColor(fg); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(6), dp(12), dp(6)); gravity = Gravity.CENTER
            background = GradientDrawable().apply { cornerRadius = dpf(20f); setColor(Color.argb(40, 255, 255, 255)) }
            setOnClickListener { buzz(this); onTap(this); armCollapse() }
        }
        lateinit var pRepeat: TextView
        lateinit var pShuffle: TextView
        lateinit var pSpeed: TextView
        fun repeatLabel() = when (player.repeatMode) { Player.REPEAT_MODE_ONE -> "Ulangi 1"; Player.REPEAT_MODE_ALL -> "Ulangi semua"; else -> "Ulangi" }
        pRepeat = pill(repeatLabel()) { t -> player.repeatMode = when (player.repeatMode) { Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE; Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL; else -> Player.REPEAT_MODE_OFF }; t.text = repeatLabel() }
        pShuffle = pill(if (player.shuffleModeEnabled) "Acak: on" else "Acak: off") { t -> player.shuffleModeEnabled = !player.shuffleModeEnabled; t.text = if (player.shuffleModeEnabled) "Acak: on" else "Acak: off" }
        val speeds = floatArrayOf(1f, 1.25f, 1.5f, 2f)
        pSpeed = pill("${player.playbackParameters.speed}x") { t ->
            val cur = player.playbackParameters.speed
            val next = speeds[(speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.01f }.let { if (it < 0) 0 else it } + 1) % speeds.size]
            player.setPlaybackParameters(androidx.media3.common.PlaybackParameters(next)); t.text = "${next}x"
        }
        actRow = LinearLayout(app).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; visibility = View.GONE
            addView(pRepeat, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
            addView(pShuffle, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
            addView(pSpeed, LinearLayout.LayoutParams(-2, -2))
        }
        playBtn = play
        val texts = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL
            addView(cTitle)
            if (IslandPrefs.cardArtist(app)) addView(cArtist)
            addView(cLyric)
        }
        val top = LinearLayout(app).apply {
            gravity = Gravity.TOP
            addView(bArt, LinearLayout.LayoutParams(dp(52), dp(52)).apply { marginEnd = dp(14) })
            addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            addView(cEq, LinearLayout.LayoutParams(dp(20), dp(18)).apply { marginStart = dp(8); topMargin = dp(2) })
        }
        val times = LinearLayout(app).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(tNow, LinearLayout.LayoutParams(dp(38), -2))
            addView(bar, LinearLayout.LayoutParams(0, dp(14), 1f).apply { marginStart = dp(8); marginEnd = dp(8) })
            addView(tLeft, LinearLayout.LayoutParams(dp(44), -2))
        }
        val controls = FrameLayout(app).apply {
            val mid = LinearLayout(app).apply { gravity = Gravity.CENTER
                addView(prev, LinearLayout.LayoutParams(dp(ps), dp(ps)).apply { marginEnd = dp(22) })
                addView(play, LinearLayout.LayoutParams(dp(pls), dp(pls)))
                addView(next, LinearLayout.LayoutParams(dp(ns), dp(ns)).apply { marginStart = dp(22) }) }
            addView(mid, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
            addView(lyr, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.END or Gravity.CENTER_VERTICAL))
            addView(atur, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.START or Gravity.CENTER_VERTICAL))
        }
        controlsView = controls
        timesView = times
        val c = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(12)); visibility = View.GONE; alpha = 0f
            addView(top)
            if (IslandPrefs.cardProgress(app)) addView(times, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            if (IslandPrefs.cardControls(app)) addView(controls, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
            addView(actRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        f.addView(c, FrameLayout.LayoutParams(-1, -1))
        bigArt = bArt; cardTitle = cTitle; cardArtist = cArtist; cardLyric = cLyric; progress = bar
        timeNow = tNow; timeLeft = tLeft; cardEq = cEq; card = c

        f.layoutParams = FrameLayout.LayoutParams(w + 2 * fl, h)
        if (peeking) hideForPeek()
        val wrap = FrameLayout(app).apply { addView(f) }
        frame = f
        attachTouch(f)

        val blur = style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR
        val params = WindowManager.LayoutParams(
            -2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or (if (blur) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(IslandPrefs.offsetX(app)); y = baseY() + dp(IslandPrefs.offsetY(app))
            blurBehindRadius = if (style == IslandPrefs.CLEAR) 36 else 60
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            setTitle("AurovaIsland")
        }
        lp = params; root = wrap
        runCatching { wm.addView(wrap, params) }.onFailure { root = null }
    }

    private fun artBg() = GradientDrawable().apply {
        if (IslandPrefs.coverRound(app)) setShape(GradientDrawable.OVAL) else cornerRadius = dpf(8f)
        setColor(Color.DKGRAY)
    }

    // ------------------------------------------------------------ touch
    /** Peek shows only the cover, title and artist. */
    private fun hideForPeek() {
        controlsView?.visibility = View.GONE
        timesView?.visibility = View.GONE
        actRow?.visibility = View.GONE
    }
    private fun revealCard() {
        peeking = false
        controlsView?.visibility = View.VISIBLE
        timesView?.visibility = View.VISIBLE
    }
    private fun openAppFromIsland() {
        runCatching {
            app.packageManager.getLaunchIntentForPackage(app.packageName)?.let { i ->
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                app.startActivity(i)
            }
        }
    }

    private fun buzz(v: View) { if (IslandPrefs.haptic(app)) v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }

    /** While the card is open, a tap anywhere outside it folds it back to the capsule. */
    private fun updateOutsideWatch(on: Boolean) {
        val r = root ?: return
        val p = lp ?: return
        val watch = WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val flags = if (on) p.flags or watch else p.flags and watch.inv()
        if (p.flags != flags) { p.flags = flags; runCatching { wm.updateViewLayout(r, p) } }
        r.setOnTouchListener(if (on) View.OnTouchListener { _, ev ->
            if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) { if (expanded && !peeking) setExpanded(false); true } else false
        } else null)
    }

    private fun attachTouch(f: View) {
        var moving = false
        var sx = 0f; var sy = 0f; var wx = 0; var wy = 0
        val det = GestureDetector(app, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                buzz(f)
                if (expanded && peeking) { revealCard(); resizeCard(); return true }
                // Open card: a second tap goes to the app, like Auvalys.
                if (expanded) { openAppFromIsland(); setExpanded(false); return true }
                when (IslandPrefs.tap(app)) {
                    1 -> if (player.isPlaying) player.pause() else player.play()
                    2 -> player.seekToNextMediaItem()
                    else -> { revealCard(); setExpanded(true) }
                }
                return true
            }
            override fun onLongPress(e: MotionEvent) {
                buzz(f)
                if (IslandPrefs.hold(app) == 1) { hiddenFor = player.currentMediaItem?.mediaId; refresh() }
                else { moving = true; sx = e.rawX; sy = e.rawY; wx = lp?.x ?: 0; wy = lp?.y ?: 0; f.animate().scaleX(1.06f).scaleY(1.06f).setDuration(120).start() }
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (vy < -900 && abs(vy) > abs(vx)) {
                    if (expanded) setExpanded(false) else { hiddenFor = player.currentMediaItem?.mediaId; refresh() }
                    return true
                }
                return false
            }
        })
        f.setOnTouchListener { v, ev ->
            det.onTouchEvent(ev)
            if (moving) {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_MOVE -> lp?.let { p ->
                        p.x = wx + (ev.rawX - sx).toInt(); p.y = wy + (ev.rawY - sy).toInt()
                        root?.let { r -> runCatching { wm.updateViewLayout(r, p) } }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        moving = false
                        v.animate().scaleX(1f).scaleY(1f).setDuration(160).start()
                        lp?.let { p ->
                            val d = app.resources.displayMetrics.density
                            IslandPrefs.putInt(app, "ox", (p.x / d).toInt()); IslandPrefs.putInt(app, "oy", ((p.y - baseY()) / d).toInt())
                        }
                    }
                }
            }
            true
        }
    }

    // ------------------------------------------------------------ data
    /** "Artist · Album"; ignores placeholder artists like "Song"/"Lagu". */
    private fun artistLine(md: androidx.media3.common.MediaMetadata): String {
        val bad = setOf("lagu", "song", "songs", "single", "video")
        val a = md.artist?.toString()?.takeIf { it.isNotBlank() && it.lowercase() !in bad }
        val al = md.albumTitle?.toString()?.takeIf { it.isNotBlank() && it != md.title?.toString() }
        return when {
            a != null && al != null && IslandPrefs.showAlbum(app) -> "$a · $al"
            a != null -> a
            else -> al ?: ""
        }
    }

    private fun bind() {
        val item = player.currentMediaItem ?: return
        val md = item.mediaMetadata
        smallTitle?.text = md.title ?: ""
        cardTitle?.text = md.title ?: ""
        cardArtist?.text = artistLine(md)
        playBtn?.setImageResource(if (player.isPlaying) R.drawable.ic_isl_pause else R.drawable.ic_isl_play)
        cardEq?.setActive(player.isPlaying)
        eq?.setActive(player.isPlaying)
        val url = md.artworkUri?.toString()
        if (url != null && url != coverUrl) {
            coverUrl = url
            thread {
                val bmp = runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
                main.post {
                    if (coverUrl == url && bmp != null) {
                        cover = bmp
                        smallArt?.setImageBitmap(bmp); bigArt?.setImageBitmap(bmp)
                        val s = IslandPrefs.style(app)
                        if (s == IslandPrefs.COVER || s == IslandPrefs.GRADIENT || IslandPrefs.eqColor(app) == 2) {
                            if (expanded) pendingRebuild = true else refresh(rebuild = true)
                        }
                    }
                }
            }
        } else cover?.let { smallArt?.setImageBitmap(it); bigArt?.setImageBitmap(it) }
    }

    private fun armCollapse() { main.removeCallbacks(collapse); main.postDelayed(collapse, IslandPrefs.autoClose(app) * 1000L) }

    private fun setExpanded(v: Boolean) {
        val f = frame ?: return
        if (expanded == v) return
        expanded = v
        updateOutsideWatch(v)
        val fromW = f.layoutParams.width; val fromH = f.layoutParams.height
        val toW = if (v) cardW() else capsuleW()
        val toH = if (v) measureCardH() else capsuleH()
        val toR = if (v) dpf(38f) else radiusFor(capsuleH())
        (f.background as? GradientDrawable)?.cornerRadius = toR
        (f.foreground as? GradientDrawable)?.cornerRadius = toR
        capsuleRow?.animate()?.alpha(if (v) 0f else 1f)?.setDuration(if (v) 100 else 220)?.setStartDelay(if (v) 0 else 120)?.start()
        card?.let { cd ->
            if (v) { cd.visibility = View.VISIBLE; cd.animate().alpha(1f).setStartDelay(140).setDuration(220).start() }
            else cd.animate().alpha(0f).setStartDelay(0).setDuration(90).withEndAction { cd.visibility = View.GONE }.start()
        }
        val y0 = lp?.y ?: 0; val y1 = if (v) dp(8) else baseY() + dp(IslandPrefs.offsetY(app))
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 620; interpolator = if (v) SpringInterp(4.8f, 10f) else SpringInterp(6.5f, 9f)
            addUpdateListener {
                val t = it.animatedValue as Float
                lp?.let { p -> p.y = (y0 + (y1 - y0) * t).toInt(); root?.let { r -> runCatching { wm.updateViewLayout(r, p) } } }
                f.layoutParams = FrameLayout.LayoutParams((fromW + (toW - fromW) * t).toInt().coerceAtLeast(dp(40)), (fromH + (toH - fromH) * t).toInt().coerceAtLeast(dp(20)))
            }
            start()
        }
        main.removeCallbacks(collapse)
        if (v) armCollapse() else {
            peeking = false
            if (pendingRebuild) { pendingRebuild = false; refresh(rebuild = true) } else refresh()
        }
    }
}

/** Damped spring: overshoots a little and settles, the way iOS animates the island. */
private class SpringInterp(private val damping: Float, private val freq: Float) : android.animation.TimeInterpolator {
    override fun getInterpolation(t: Float): Float =
        (1.0 - Math.exp((-damping * t).toDouble()) * Math.cos((freq * t).toDouble())).toFloat()
}
