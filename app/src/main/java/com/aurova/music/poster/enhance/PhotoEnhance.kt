package com.aurova.music.poster.enhance

import android.graphics.Bitmap

/** How much the poster's photo is enhanced: off, light (Tajam) or strong (HD). Values are the ids the poster uses. */
enum class PhotoEnhance(val id: String) {
    OFF("off"), SHARP("sharp"), HD("hd");

    companion object {
        fun of(id: String): PhotoEnhance = entries.firstOrNull { it.id == id } ?: OFF
    }
}

/** Settings of the fast filter for one level (brightness values 0..255). */
internal class FilterParams(
    /** Edge-keeping smoothing: brightness differences well under this are treated as noise or blocks. */
    val noise: Float,
    /** Unsharp amount at the shown size. */
    val sharpen: Float,
    /** How far the sharpened brightness may go past the 3 x 3 range around a pixel (share of that range). */
    val overshoot: Float,
    /** Local contrast against a wide blur. */
    val clarity: Float,
) {
    companion object {
        /** No sharpening where the 3 x 3 range is under FLAT_LOW; full from FLAT_HIGH (no boosted noise). */
        const val FLAT_LOW = 2f
        const val FLAT_HIGH = 12f

        fun of(level: PhotoEnhance): FilterParams? = when (level) {
            PhotoEnhance.OFF -> null
            PhotoEnhance.SHARP -> FilterParams(noise = 3.5f, sharpen = 1.0f, overshoot = 0.12f, clarity = 0.15f)
            PhotoEnhance.HD -> FilterParams(noise = 5f, sharpen = 1.6f, overshoot = 0.06f, clarity = 0.25f)
        }
    }
}

/** A Bitmap (opaque ARGB_8888) as [Pixels]. */
private class BitmapPixels(private val bitmap: Bitmap) : Pixels {
    override val width: Int get() = bitmap.width
    override val height: Int get() = bitmap.height
    override fun read(dst: IntArray, x: Int, y: Int, w: Int, h: Int) = bitmap.getPixels(dst, 0, w, x, y, w, h)
    override fun write(src: IntArray, x: Int, y: Int, w: Int, h: Int) = bitmap.setPixels(src, 0, w, x, y, w, h)
}

/** Returns [src] enhanced at its own size, or [src] itself when the level is off. Run it off the main thread. */
fun enhancePhoto(src: Bitmap, level: PhotoEnhance): Bitmap {
    val params = FilterParams.of(level) ?: return src
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    EnhanceFilter(params).run(BitmapPixels(src), BitmapPixels(out))
    return out
}
