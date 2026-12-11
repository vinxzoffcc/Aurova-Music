package com.aurova.music.island

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Animated equalizer: bars, wave or dots. Only animates while [active]. */
class EqView(ctx: Context) : View(ctx) {
    var shape = 0
        set(v) { field = v; invalidate() }
    var color = 0xFFFFB020.toInt()
        set(v) { field = v; paint.color = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = this@EqView.color; strokeCap = Paint.Cap.ROUND; style = Paint.Style.FILL }
    private var t = 0f
    private var active = false
    private val path = Path()
    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    fun setActive(a: Boolean) {
        active = a
        if (a && isAttachedToWindow) { if (!anim.isStarted) anim.start() } else anim.cancel()
        invalidate()
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); if (active && !anim.isStarted) anim.start() }
    override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        when (shape) {
            1 -> { // wave
                paint.style = Paint.Style.STROKE; paint.strokeWidth = h * 0.12f
                path.reset()
                val amp = h * (if (active) 0.32f else 0.08f)
                var x = 0f
                while (x <= w) {
                    val y = h / 2 + amp * sin(2 * PI * (x / w * 1.6 + t)).toFloat()
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += 2f
                }
                c.drawPath(path, paint)
            }
            2 -> { // dots
                paint.style = Paint.Style.FILL
                val r = h * 0.12f
                for (i in 0 until 3) {
                    val cx = w * (0.2f + 0.3f * i)
                    val bounce = if (active) abs(sin(2 * PI * (t + i * 0.18))).toFloat() else 0f
                    c.drawCircle(cx, h * 0.72f - bounce * h * 0.4f, r, paint)
                }
            }
            else -> { // bars
                paint.style = Paint.Style.FILL
                val n = 5; val gap = w * 0.08f; val bw = (w - gap * (n - 1)) / n
                for (i in 0 until n) {
                    val f = if (active) 0.3f + 0.7f * abs(sin(2 * PI * (t * (1 + i % 2) + i * 0.23))).toFloat() else 0.25f
                    val bh = h * f
                    val left = i * (bw + gap)
                    c.drawRoundRect(left, (h - bh) / 2, left + bw, (h + bh) / 2, bw / 2, bw / 2, paint)
                }
            }
        }
    }
}
