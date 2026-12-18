package com.aurova.music.island

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/**
 * The island capsule when it hugs the top edge: its top corners flare outward into the
 * screen edge with a concave curve, like the Auvalys island. [flare] is the width of
 * each flare, so the drawn pill is [flare] narrower than the bounds on both sides.
 */
class FlareCapsuleDrawable(
    fillColor: Int,
    rimColor: Int,
    private val radius: Float,
    private val flare: Float,
    rimWidth: Float,
) : Drawable() {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = fillColor }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = rimWidth; color = rimColor }
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        val r = b.right.toFloat()
        val bt = b.bottom.toFloat()
        val fl = flare.coerceIn(0f, (r - l) / 2f - 1f)
        val pl = l + fl
        val pr = r - fl
        val rad = radius.coerceIn(0f, minOf((pr - pl) / 2f, (bt - t) / 2f))
        path.rewind()
        path.moveTo(l, t)
        path.quadTo(pl, t, pl, t + fl)
        path.lineTo(pl, bt - rad)
        path.quadTo(pl, bt, pl + rad, bt)
        path.lineTo(pr - rad, bt)
        path.quadTo(pr, bt, pr, bt - rad)
        path.lineTo(pr, t + fl)
        path.quadTo(pr, t, r, t)
        path.close()
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, rimPaint)
    }

    override fun setAlpha(alpha: Int) { fillPaint.alpha = alpha; rimPaint.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fillPaint.colorFilter = colorFilter }
    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
