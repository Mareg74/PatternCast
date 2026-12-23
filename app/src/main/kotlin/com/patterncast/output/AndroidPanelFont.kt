package com.patterncast.output

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import com.patterncast.core.text.LabelMask
import com.patterncast.core.text.PanelFont
import kotlin.math.min

private const val MAX_TEXT_PX = 18f
private const val PAD = 2

class AndroidPanelFont : PanelFont {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        color = Color.WHITE
        textAlign = Paint.Align.LEFT
        isSubpixelText = false
    }
    private val bounds = Rect()
    private val cache = HashMap<String, LabelMask>()

    override fun mask(text: String, boxW: Int, boxH: Int): LabelMask {
        if (boxW < 8 || boxH < 8) return LabelMask.EMPTY
        val key = "$boxW×$boxH:$text"
        cache[key]?.let { return it }
        val built = raster(text, boxW, boxH)
        cache[key] = built
        return built
    }

    private fun raster(text: String, boxW: Int, boxH: Int): LabelMask {
        var size = min(boxH.toFloat(), MAX_TEXT_PX)
        var width = 0
        var height = 0
        var drawX = 0f
        var drawY = 0f
        while (size >= 8f) {
            paint.textSize = size
            paint.getTextBounds(text, 0, text.length, bounds)
            width = bounds.width() + PAD * 2
            height = bounds.height() + PAD * 2
            drawX = PAD - bounds.left.toFloat()
            drawY = PAD - bounds.top.toFloat()
            if (bounds.width() > 0 && width in 1..boxW && height in 1..boxH) break
            size -= 1f
        }
        if (size < 8f || width <= 0 || height <= 0) return LabelMask.EMPTY
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.density = Bitmap.DENSITY_NONE
        Canvas(bitmap).apply { density = Bitmap.DENSITY_NONE }.drawText(text, drawX, drawY, paint)
        val argb = IntArray(width * height)
        bitmap.getPixels(argb, 0, width, 0, 0, width, height)
        bitmap.recycle()
        val alpha = IntArray(argb.size) { index -> coverage(argb[index]) }
        return LabelMask(width, height, alpha)
    }

    private fun coverage(pixel: Int): Int {
        val alpha = pixel ushr 24
        val red = (pixel shr 16) and 0xFF
        val green = (pixel shr 8) and 0xFF
        val blue = pixel and 0xFF
        return if (alpha >= 250 && (red < 250 || green < 250 || blue < 250)) (red + green + blue) / 3 else alpha
    }
}
