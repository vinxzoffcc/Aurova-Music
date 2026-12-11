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
import java.net.URL
import kotlin.concurrent.thread
import kotlin.math.abs

/**
 * System-wide "Dynamic Island": a capsule at the top of the screen, drawn over other apps
 * while music plays (never over Aurova itself). Tap/hold/swipe behaviour is configurable.
 */
class IslandOverlay(private val app: Application, private val player: Player) {
    private val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val main = Handler(Looper.getMainLooper())
    private var root: FrameLayout? = null
    private var frame: FrameLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private var expanded = false
    private var startedActivities = 0
    private var cover: Bitmap? = null
    private var coverUrl: String? = null
    private var hiddenFor: String? = null

    private var capsuleRow: LinearLayout? = null
    private var smallArt: ImageView? = null
    private var bigArt: ImageView? = null
    private var smallTitle: TextView? = null
    private var cardTitle: TextView? = null
    private var cardArtist: TextView? = null
    private var progress: ProgressBar? = null
    private var playBtn: ImageView? = null
    private var eq: EqView? = null
    private var card: LinearLayout? = null

    private fun dp(v: Int) = (v * app.resources.displayMetrics.density).toInt()
    private fun dpf(v: Float) = v * app.resources.displayMetrics.density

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
        override fun onEvents(p: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) hiddenFor = null
            main.post { refresh() }
        }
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
            player.currentMediaItem != null && player.currentMediaItem?.mediaId != hiddenFor &&
            (player.isPlaying || player.playbackState == Player.STATE_BUFFERING || expanded)

    private fun refresh(rebuild: Boolean = false) {
        if (!shouldShow()) { remove(); return }
        if (root == null || rebuild) { remove(); add() }
        bind()
    }

    private fun remove() {
        main.removeCallbacks(collapse)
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
    private fun cardW() = app.resources.displayMetrics.widthPixels - dp(24)

    private fun statusBarH(): Int {
        val id = app.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) app.resources.getDimensionPixelSize(id) else dp(28)
    }
    private fun baseY(): Int = if (IslandPrefs.hugTop(app)) dp(2) else ((statusBarH() - capsuleH()) / 2).coerceAtLeast(0)

    private fun add() {
        val style = IslandPrefs.style(app)
        val (bg, fg) = IslandPrefs.palette(style, isDark(), avgColor())
        val w = capsuleW(); val h = capsuleH()

        val f = FrameLayout(app)
        f.background = GradientDrawable().apply {
            cornerRadius = radiusFor(h)
            if (style == IslandPrefs.GRADIENT) { colors = intArrayOf(bg, Color.BLACK); orientation = GradientDrawable.Orientation.LEFT_RIGHT } else setColor(bg)
        }
        f.clipToOutline = true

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
        f.addView(row, FrameLayout.LayoutParams(-1, -1))
        smallArt = sArt; smallTitle = sTitle; eq = e; capsuleRow = row

        // ---- expanded card
        val bArt = ImageView(app).apply { scaleType = ImageView.ScaleType.CENTER_CROP; clipToOutline = true; background = artBg() }
        val cTitle = TextView(app).apply { setTextColor(fg); textSize = 15f; typeface = Typeface.DEFAULT_BOLD; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val cArtist = TextView(app).apply { setTextColor(fg); alpha = 0.65f; textSize = 13f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
        val bar = ProgressBar(app, null, android.R.attr.progressBarStyleHorizontal).apply { max = 1000; progressTintList = android.content.res.ColorStateList.valueOf(fg) }
        fun btn(res: Int, onClick: () -> Unit) = ImageView(app).apply {
            setImageResource(res); setColorFilter(fg); setPadding(dp(16), dp(6), dp(16), dp(6))
            setOnClickListener { onClick(); buzz(this); armCollapse() }
        }
        val prev = btn(android.R.drawable.ic_media_previous) { player.seekToPreviousMediaItem() }
        val play = btn(android.R.drawable.ic_media_pause) { if (player.isPlaying) player.pause() else player.play() }
        val next = btn(android.R.drawable.ic_media_next) { player.seekToNextMediaItem() }
        val controls = LinearLayout(app).apply { gravity = Gravity.CENTER; addView(prev); addView(play); addView(next) }
        val text = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL
            addView(cTitle); if (IslandPrefs.cardArtist(app)) addView(cArtist)
            if (IslandPrefs.cardProgress(app)) addView(bar, LinearLayout.LayoutParams(-1, dp(14)).apply { topMargin = dp(8) })
        }
        val c = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(14), dp(16), dp(8)); visibility = View.GONE; alpha = 0f
            val top = LinearLayout(app).apply { gravity = Gravity.CENTER_VERTICAL
                addView(bArt, LinearLayout.LayoutParams(dp(58), dp(58)).apply { marginEnd = dp(12) })
                addView(text, LinearLayout.LayoutParams(0, -2, 1f)) }
            addView(top)
            if (IslandPrefs.cardControls(app)) addView(controls, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        }
        f.addView(c, FrameLayout.LayoutParams(-1, -1))
        bigArt = bArt; cardTitle = cTitle; cardArtist = cArtist; progress = bar; playBtn = play; card = c

        f.layoutParams = FrameLayout.LayoutParams(w, h)
        val wrap = FrameLayout(app).apply { addView(f) }
        frame = f
        attachTouch(f)

        val blur = style == IslandPrefs.BLUR || style == IslandPrefs.CLEAR
        val params = WindowManager.LayoutParams(
            -2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or (if (blur) WindowManager.LayoutParams.FLAG_BLUR_BEHIND else 0),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(IslandPrefs.offsetX(app)); y = baseY() + dp(IslandPrefs.offsetY(app))
            blurBehindRadius = if (style == IslandPrefs.CLEAR) 20 else 40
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
    private fun buzz(v: View) { if (IslandPrefs.haptic(app)) v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }

    private fun attachTouch(f: View) {
        var moving = false
        var sx = 0f; var sy = 0f; var wx = 0; var wy = 0
        val det = GestureDetector(app, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                buzz(f)
                if (expanded) { setExpanded(false); return true }
                when (IslandPrefs.tap(app)) {
                    1 -> if (player.isPlaying) player.pause() else player.play()
                    2 -> player.seekToNextMediaItem()
                    else -> setExpanded(true)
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
    private fun bind() {
        val item = player.currentMediaItem ?: return
        val md = item.mediaMetadata
        smallTitle?.text = md.title ?: ""
        cardTitle?.text = md.title ?: ""
        cardArtist?.text = md.artist ?: ""
        playBtn?.setImageResource(if (player.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play)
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
                        if (s == IslandPrefs.COVER || s == IslandPrefs.GRADIENT || IslandPrefs.eqColor(app) == 2) refresh(rebuild = true)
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
        val fromW = f.layoutParams.width; val fromH = f.layoutParams.height
        val toW = if (v) cardW() else capsuleW()
        val toH = if (v) dp(if (IslandPrefs.cardControls(app)) 150 else 100) else capsuleH()
        val toR = if (v) dpf(30f) else radiusFor(capsuleH())
        (f.background as? GradientDrawable)?.cornerRadius = toR
        capsuleRow?.animate()?.alpha(if (v) 0f else 1f)?.setDuration(if (v) 100 else 220)?.setStartDelay(if (v) 0 else 120)?.start()
        card?.let { cd ->
            if (v) { cd.visibility = View.VISIBLE; cd.animate().alpha(1f).setStartDelay(140).setDuration(220).start() }
            else cd.animate().alpha(0f).setStartDelay(0).setDuration(90).withEndAction { cd.visibility = View.GONE }.start()
        }
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 460; interpolator = OvershootInterpolator(if (v) 1.1f else 0.8f)
            addUpdateListener {
                val t = it.animatedValue as Float
                f.layoutParams = FrameLayout.LayoutParams((fromW + (toW - fromW) * t).toInt().coerceAtLeast(dp(40)), (fromH + (toH - fromH) * t).toInt().coerceAtLeast(dp(20)))
            }
            start()
        }
        main.removeCallbacks(collapse)
        if (v) armCollapse() else refresh()
    }
}
