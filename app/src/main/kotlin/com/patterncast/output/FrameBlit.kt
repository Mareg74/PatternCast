package com.patterncast.output

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import com.patterncast.core.frame.FrameBuffer

object FrameBlit {
    private val nearest = Paint().apply { isFilterBitmap = false }
    private var packed: IntArray = IntArray(0)

    fun bitmapFrom(buffer: FrameBuffer, existing: Bitmap? = null): Bitmap {
        val bitmap = reusable(existing, buffer.width, buffer.height)
        val count = buffer.width * buffer.height
        if (count <= 0) return bitmap
        if (packed.size != count) packed = IntArray(count)
        buffer.copyArgb(packed)
        bitmap.setPixels(packed, 0, buffer.width, 0, 0, buffer.width, buffer.height)
        return bitmap
    }

    fun draw(canvas: Canvas, bitmap: Bitmap, shiftLeft: Int = 0) {
        val width = bitmap.width
        val shift = if (width <= 0) 0 else ((shiftLeft % width) + width) % width
        if (shift == 0) {
            canvas.drawBitmap(bitmap, 0f, 0f, nearest)
            return
        }
        val height = bitmap.height
        val kept = width - shift
        canvas.drawBitmap(bitmap, android.graphics.Rect(shift, 0, width, height), android.graphics.Rect(0, 0, kept, height), nearest)
        // The link reads the first `shift` pixels of a line from the end of the
        // previous line, so the wrapped strip must come from the next line.
        if (height > 1) {
            canvas.drawBitmap(bitmap, android.graphics.Rect(0, 1, shift, height), android.graphics.Rect(kept, 0, width, height - 1), nearest)
        }
        canvas.drawBitmap(bitmap, android.graphics.Rect(0, 0, shift, 1), android.graphics.Rect(kept, height - 1, width, height), nearest)
    }

    fun drawScaled(canvas: Canvas, bitmap: Bitmap) {
        canvas.drawBitmap(bitmap, null, android.graphics.Rect(0, 0, canvas.width, canvas.height), nearest)
    }

    fun previewBitmap(source: Bitmap, previewWidth: Int, previewHeight: Int): Bitmap {
        if (previewWidth <= 0 || previewHeight <= 0) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }
        val bitmap = Bitmap.createBitmap(previewWidth, previewHeight, Bitmap.Config.ARGB_8888)
        val sourceWidth = source.width
        val sourceHeight = source.height
        if (sourceWidth <= 0 || sourceHeight <= 0) return bitmap
        val pixels = IntArray(previewWidth * previewHeight)
        var index = 0
        for (y in 0 until previewHeight) {
            val sy = (y.toLong() * sourceHeight / previewHeight).toInt()
            for (x in 0 until previewWidth) {
                val sx = (x.toLong() * sourceWidth / previewWidth).toInt()
                pixels[index++] = source.getPixel(sx, sy)
            }
        }
        bitmap.setPixels(pixels, 0, previewWidth, 0, 0, previewWidth, previewHeight)
        return bitmap
    }

    private fun reusable(existing: Bitmap?, width: Int, height: Int): Bitmap {
        if (existing != null && !existing.isRecycled && existing.width == width && existing.height == height) {
            return existing
        }
        val created = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        if (existing != null && !existing.isRecycled) existing.recycle()
        return created
    }
}
