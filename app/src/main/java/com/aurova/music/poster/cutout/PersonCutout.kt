package com.aurova.music.poster.cutout

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Cuts the person out of a photo, for the poster's "person in front" layer. Uses Google's selfie segmentation (ML Kit,
 * on the device, no network). Returns the photo with its alpha set to the person, at the photo's size, or null.
 */
object PersonCutout {
    suspend fun cut(photo: Bitmap): Bitmap? {
        val segmenter = SelfieSegmentation.getClient(
            SelfieSegmenterOptions.Builder()
                .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                .enableRawSizeMask()
                .build(),
        )
        return try {
            val mask = segmenter.process(InputImage.fromBitmap(photo, 0)).awaitResult()
            val mw = mask.width
            val mh = mask.height
            // one float per mask pixel: how sure it is that the pixel is a person (0..1)
            val conf = mask.buffer.duplicate().order(ByteOrder.nativeOrder()).asFloatBuffer()
            val w = photo.width
            val h = photo.height
            val px = IntArray(w * h)
            photo.getPixels(px, 0, w, 0, 0, w, h)
            for (y in 0 until h) {
                val fy = ((y + 0.5f) * mh / h - 0.5f).coerceIn(0f, mh - 1f)
                val y0 = floor(fy).toInt()
                val y1 = minOf(mh - 1, y0 + 1)
                val ty = fy - y0
                for (x in 0 until w) {
                    val fx = ((x + 0.5f) * mw / w - 0.5f).coerceIn(0f, mw - 1f)
                    val x0 = floor(fx).toInt()
                    val x1 = minOf(mw - 1, x0 + 1)
                    val tx = fx - x0
                    val top = conf.get(y0 * mw + x0) * (1 - tx) + conf.get(y0 * mw + x1) * tx
                    val bottom = conf.get(y1 * mw + x0) * (1 - tx) + conf.get(y1 * mw + x1) * tx
                    val a = ((top * (1 - ty) + bottom * ty) * 255f).roundToInt().coerceIn(0, 255)
                    val i = y * w + x
                    px[i] = (a shl 24) or (px[i] and 0x00FFFFFF)
                }
            }
            Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        } catch (e: Exception) {
            null
        } finally {
            segmenter.close()
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
    }
}
