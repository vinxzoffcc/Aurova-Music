package com.aurova.music.poster.stickers

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader

/** A sticker on the poster: a sparkle we draw, or a cut-out from a photo. Positions are fractions of the poster. */
data class PosterSticker(
    val uid: String,
    val kind: StickerKind,
    val bitmap: Bitmap? = null,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    /** Width as a share of the poster width. */
    val size: Float = 0.3f,
    val turn: Float = 0f,
    val mirror: Boolean = false,
)

enum class StickerKind { SPARKLE, USER }

/**
 * Draws [s] on a poster of [fw] x [fh] pixels, moved by [dx], [dy] pixels (the background-depth shift of the motion).
 */
fun drawPosterSticker(c: Canvas, s: PosterSticker, fw: Float, fh: Float, dx: Float = 0f, dy: Float = 0f) {
    val w = s.size * fw
    c.save()
    c.translate(s.x * fw + dx, s.y * fh + dy)
    c.rotate(s.turn)
    if (s.mirror) c.scale(-1f, 1f)
    when (s.kind) {
        StickerKind.SPARKLE -> {
            val k = w / 240f
            c.scale(k, k)
            c.drawCircle(0f, 0f, 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(0f, 0f, 80f, 0x66FFF4E0, 0x00FFE2BC, Shader.TileMode.CLAMP)
            })
            c.drawPath(sparkle, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(0f, 0f, 120f, intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF6E8.toInt(), 0xFFFFE0B0.toInt()),
                    floatArrayOf(0f, 0.4f, 1f), Shader.TileMode.CLAMP)
            })
        }
        StickerKind.USER -> {
            val b = s.bitmap ?: run { c.restore(); return }
            val k = w / b.width
            val m = Matrix().apply { setScale(k, k); postTranslate(-w / 2f, -b.height * k / 2f) }
            c.drawBitmap(b, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
    }
    c.restore()
}

/** Whether [off] (a touch, in pixels of a [fw] x [fh] poster) is on the sticker [s]. */
fun stickerHit(s: PosterSticker, offX: Float, offY: Float, fw: Float, fh: Float): Boolean {
    val cx = s.x * fw
    val cy = s.y * fh
    val r = s.size * fw * 0.5f
    val dx = offX - cx
    val dy = offY - cy
    return dx * dx + dy * dy <= r * r
}

/** A four-pointed sparkle, 240 units across. */
private val sparkle: Path = Path().apply {
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0 - 90.0)
        val r = if (i % 2 == 0) 120.0 else 30.0
        val x = (Math.cos(a) * r).toFloat()
        val y = (Math.sin(a) * r).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}
