package com.daingai.studio.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentationResult
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.tasks.await
import java.nio.FloatBuffer

object BackgroundRemover {
    suspend fun remove(bitmap: Bitmap): Bitmap? {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result: SubjectSegmentationResult = segmenter.process(image).await()
            val maskBuffer = result.foregroundConfidenceMask ?: return null
            val w = bitmap.width
            val h = bitmap.height
            // Fallback to bitmap dimensions for mask; ML Kit mask dimensions match input in this API usage.
            val maskW = w
            val maskH = h
            val buffer: FloatBuffer = maskBuffer
            buffer.rewind()
            val confidences = FloatArray(maskW * maskH)
            buffer.get(confidences)
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            for (y in 0 until h) {
                val my = y.coerceIn(0, maskH - 1)
                for (x in 0 until w) {
                    val mx = x.coerceIn(0, maskW - 1)
                    val conf = confidences[my * maskW + mx].coerceIn(0f, 1f)
                    val idx = y * w + x
                    val p = pixels[idx]
                    val a = (Color.alpha(p).toFloat() * conf).toInt().coerceIn(0, 255)
                    pixels[idx] = Color.argb(a, Color.red(p), Color.green(p), Color.blue(p))
                }
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        } finally {
            segmenter.close()
        }
    }
}
