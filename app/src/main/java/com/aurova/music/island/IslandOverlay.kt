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
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.Player
import java.net.URL
import kotlin.concurrent.thread

/**
 * System-wide "Dynamic Island": a small capsule at the top of the screen, drawn over other
 * apps while music plays (never over Aurova itself). Tap it to open a card with controls.
 */
class IslandOverlay(private val app: Application, private val player: Player) {
    private val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var expanded = false
    private var startedActivities = 0
    private var cover: Bitmap? = null
    private var coverUrl: String? = null

    private var artView: ImageView? = null
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var progress: ProgressBar? = null
    private var playBtn: ImageView? = null
    private var bars: TextView? = null
    private var card: LinearLayout? = null

    private fun dp(v: Int) = (v * app.resources.displayMetrics.density).toInt()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> main.post { refresh(rebuild = true) } }
    private val ticker = object : Runnable {
        override fun run() {
            if (expanded) progress?.let {
                val d = player.duration
                if (d > 0) it.progress = (player.currentPosition * 1000 / d).toInt()
            }
            main.postDelayed(this, 500)
        }
    }
    private val collapse = Runnable { setExpanded(false) }

    private val playerListener = object : Player.Listener {
        override fun onEvents(p: Player, events: Player.Events) { main.post { refresh() } }
    }

    fun start() {
        player.addListener(playerListener)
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
        refresh()
    }

    fun stop() {
        player.removeListener(playerListener)
        IslandPrefs.prefs(app).unregisterOnSharedPreferenceChangeListener(prefListener)
        main.removeCallbacksAndMessages(null)
        remove()
    }

    private fun shouldShow() =
        IslandPrefs.enabled(app) && IslandPrefs.hasPermission(app) && startedActivities == 0 &&
            player.currentMediaItem != null && (player.isPlaying || player.playbackState == Player.STATE_BUFFERING || expanded)

    private fun refresh(rebuild: Boolean = false) {
        if (!shouldShow()) { remove(); return }
        if (root == null || rebuild) { remove(); add() }
        bind()
    }

    private fun remove() {
        main.removeCallbacks(collapse)
        root?.let { runCatching { wm.removeView(it) } }
        root = null; expanded = false
    }

    // ------------------------------------------------------------ look
    private fun isDark(): Boolean =
        (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun palette(): Pair<Int, Int> { // background, text
        val s = IslandPrefs.style(app)
        val avg = cover?.let { Bitmap.createScaledBitmap(it, 1, 1, true).getPixel(0, 0) } ?: Color.BLACK
        val dark = Color.rgb((Color.red(avg) * 0.55f).toInt(), (Color.green(avg) * 0.55f).toInt(), (Color.blue(avg) * 0.55f).toInt())
        return when (s) {
            IslandPrefs.WHITE -> Color.parseColor("#F2F2F7") to Color.BLACK
            IslandPrefs.AUTO -> if (isDark()) Color.BLACK to Color.WHITE else Color.parseColor("#F2F2F7") to Color.BLACK
            IslandPrefs.BLUR -> Color.parseColor("#B31C1C1E") to Color.WHITE
            IslandPrefs.CLEAR -> Color.parseColor("#59000000") to Color.WHITE
            IslandPrefs.COVER -> dark to Color.WHITE
            IslandPrefs.GRADIENT -> dark to Color.WHITE
            else -> Color.BLACK to Color.WHITE
        }
    }

    private fun capsuleW() = dp(when (IslandPrefs.size(app)) { 0 -> 96; 2 -> 150; else -> 120 })
    private fun capsuleH() = dp(when (IslandPrefs.size(app)) { 0 -> 30; 2 -> 40; else -> 34 })
    private fun cardW() = app.resources.displayMetrics.widthPixels - dp(24)
    private fun cardH() = dp(150)

    private fun statusBarH(): Int {
        val id = app.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) app.resources.getDimensionPixelSize(id) else dp(28)
    }

    private fun add() {
        val (bg, fg) = palette()
        val s = IslandPrefs.style(app)
        val frame = FrameLayout(app)
        val shape = GradientDrawable().apply {
            cornerRadius = capsuleH() / 2f
            if (s == IslandPrefs.GRADIENT) { colors = intArrayOf(bg, Color.BLACK); orientation = GradientDrawable.Orientation.LEFT_RIGHT } else setColor(bg)
        }
        frame.background = shape
        frame.clipToOutline = true

        // Collapsed: cover + bars
        val art = ImageView(app).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true
            background = GradientDrawable().apply { setShape(GradientDrawable.OVAL); setColor(Color.DKGRAY) } }
        val b = TextView(app).apply { text = "▋▂▅"; setTextColor(fg); textSize = 9f; typeface = Typeface.DEFAULT_BOLD }
        frame.addView(art, FrameLayout.LayoutParams(capsuleH() - dp(8), capsuleH() - dp(8), Gravity.START or Gravity.CENTER_VERTICAL).apply { marginStart = dp(4) })
        frame.addView(b, FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL).apply { marginEnd = dp(12) })
        artView = art; bars = b

        // Expanded card (hidden until tapped)
        val titleTv = TextView(app).apply { setTextColor(fg); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val artist = TextView(app).apply { setTextColor(fg); alpha = 0.65f; textSize = 13f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val bar = ProgressBar(app, null, android.R.attr.progressBarStyleHorizontal).apply { max = 1000 }
        fun btn(res: Int, onClick: () -> Unit) = ImageView(app).apply {
            setImageResource(res); setColorFilter(fg); setPadding(dp(14), dp(6), dp(14), dp(6)); setOnClickListener { onClick(); armCollapse() }
        }
        val prev = btn(android.R.drawable.ic_media_previous) { player.seekToPreviousMediaItem() }
        val play = btn(android.R.drawable.ic_media_pause) { if (player.isPlaying) player.pause() else player.play() }
        val next = btn(android.R.drawable.ic_media_next) { player.seekToNextMediaItem() }
        playBtn = play; titleView = titleTv; artistView = artist; progress = bar
        val controls = LinearLayout(app).apply { gravity = Gravity.CENTER; addView(prev); addView(play); addView(next) }
        val c = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(80), dp(14), dp(16), dp(8)); visibility = View.GONE; alpha = 0f
            addView(titleTv); addView(artist)
            addView(bar, LinearLayout.LayoutParams(-1, dp(14)).apply { topMargin = dp(6) })
            addView(controls, LinearLayout.LayoutParams(-1, -2))
        }
        card = c
        frame.addView(c, FrameLayout.LayoutParams(-1, -1))

        frame.layoutParams = FrameLayout.LayoutParams(capsuleW(), capsuleH())
        val wrap = FrameLayout(app).apply { addView(frame) }
        wrap.setOnClickListener { setExpanded(!expanded) }
        frame.setOnClickListener { if (!expanded) setExpanded(true) }

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                (if (s == IslandPrefs.BLUR || s == IslandPrefs.CLEAR) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = ((statusBarH() - capsuleH()) / 2).coerceAtLeast(dp(2)) + dp(IslandPrefs.offset(app))
            blurBehindRadius = if (s == IslandPrefs.CLEAR) 20 else 40
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            title = "AurovaIsland"
        }
        params = lp
        root = wrap
        runCatching { wm.addView(wrap, lp) }.onFailure { root = null }
    }

    private fun bind() {
        val item = player.currentMediaItem ?: return
        val md = item.mediaMetadata
        titleView?.text = md.title ?: ""
        artistView?.text = md.artist ?: ""
        playBtn?.setImageResource(if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
        bars?.alpha = if (player.isPlaying) 1f else 0.4f
        val url = md.artworkUri?.toString()
        if (url != null && url != coverUrl) {
            coverUrl = url
            thread {
                val bmp = runCatching { URL(url).openStream().use { BitmapFactory.decodeStream(it) } }.getOrNull()
                main.post {
                    if (coverUrl == url && bmp != null) {
                        cover = bmp
                        artView?.setImageBitmap(bmp)
                        val s = IslandPrefs.style(app)
                        if (s == IslandPrefs.COVER || s == IslandPrefs.GRADIENT) refresh(rebuild = true)
                    }
                }
            }
        } else cover?.let { artView?.setImageBitmap(it) }
    }

    private fun armCollapse() { main.removeCallbacks(collapse); main.postDelayed(collapse, 5000) }

    private fun setExpanded(v: Boolean) {
        val frame = root?.getChildAt(0) as? FrameLayout ?: return
        if (expanded == v) return
        expanded = v
        val fromW = frame.layoutParams.width; val fromH = frame.layoutParams.height
        val toW = if (v) cardW() else capsuleW(); val toH = if (v) cardH() else capsuleH()
        val radius = if (v) dp(30).toFloat() else capsuleH() / 2f
        card?.apply { if (v) { visibility = View.VISIBLE; animate().alpha(1f).setStartDelay(120).setDuration(200).start() } else { animate().alpha(0f).setStartDelay(0).setDuration(100).withEndAction { visibility = View.GONE }.start() } }
        bars?.animate()?.alpha(if (v) 0f else 1f)?.setDuration(150)?.start()
        (frame.background as? GradientDrawable)?.cornerRadius = radius
        // The cover moves to the top-left of the card.
        artView?.let { a ->
            val size = if (v) dp(56) else capsuleH() - dp(8)
            val lp = a.layoutParams as FrameLayout.LayoutParams
            lp.width = size; lp.height = size
            lp.gravity = if (v) Gravity.START or Gravity.TOP else Gravity.START or Gravity.CENTER_VERTICAL
            lp.marginStart = if (v) dp(14) else dp(4); lp.topMargin = if (v) dp(14) else 0
            a.layoutParams = lp
        }
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320; interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                val t = it.animatedValue as Float
                frame.layoutParams = FrameLayout.LayoutParams((fromW + (toW - fromW) * t).toInt(), (fromH + (toH - fromH) * t).toInt())
            }
            start()
        }
        main.removeCallbacks(collapse)
        if (v) armCollapse() else refresh()
    }
}
