package com.patterncast.output

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.patterncast.core.frame.FrameBuffer

object FrameBlit {
    fun bitmapFrom(buffer: FrameBuffer, existing: Bitmap? = null): Bitmap {
        val bitmap = reusable(existing, buffer.width, buffer.height)
        if (buffer.width <= 0 || buffer.height <= 0) return bitmap
        val pixels = IntArray(buffer.width * buffer.height)
        var index = 0
        for (y in 0 until buffer.height) {
            for (x in 0 until buffer.width) {
                val rgb = buffer.get(x, y)
                pixels[index++] = Color.rgb(
                    rgb.r.coerceIn(0, 255),
                    rgb.g.coerceIn(0, 255),
                    rgb.b.coerceIn(0, 255),
                )
            }
        }
        bitmap.setPixels(pixels, 0, buffer.width, 0, 0, buffer.width, buffer.height)
        return bitmap
    }

    fun draw(canvas: Canvas, bitmap: Bitmap) {
        val paint = Paint()
        paint.isFilterBitmap = false
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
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
