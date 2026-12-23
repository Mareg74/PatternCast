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

    fun draw(canvas: Canvas, bitmap: Bitmap) {
        canvas.drawBitmap(bitmap, 0f, 0f, nearest)
    }

    fun drawScaled(canvas: Canvas, bitmap: Bitmap) {
        canvas.drawBitmap(bitmap, null, android.graphics.Rect(0, 0, canvas.width, canvas.height), nearest)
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
