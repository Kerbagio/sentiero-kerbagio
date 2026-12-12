// UI layer (drawing): the round badges on the map (the hiker, Start and Finish) and the small
// direction arrow. MapLibre needs bitmaps, not Compose icons, so they are drawn here once from the
// app's own vector icons. The rows below the map use the same hiker and colors.
package com.anthony.sentiero.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat

/** A colored circle with a white ring and a white icon in the middle. */
fun badge(context: Context, @ColorInt color: Int, @DrawableRes icon: Int, sizeDp: Int): Bitmap {
    val size = (sizeDp * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val middle = size / 2f
    paint.color = Color.WHITE
    canvas.drawCircle(middle, middle, middle, paint)
    paint.color = color
    canvas.drawCircle(middle, middle, middle * 0.86f, paint)
    ContextCompat.getDrawable(context, icon)?.mutate()?.apply {
        setTint(Color.WHITE)
        val edge = (size * 0.2f).toInt()
        setBounds(edge, edge, size - edge, size - edge)
        draw(canvas)
    }
    return bitmap
}

/** A white ">" that the map repeats along the open trail, pointing from start to finish. */
fun directionArrow(context: Context): Bitmap {
    val size = (8 * context.resources.displayMetrics.density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = size * 0.16f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val path = Path().apply {
        moveTo(size * 0.4f, size * 0.28f)
        lineTo(size * 0.62f, size * 0.5f)
        lineTo(size * 0.4f, size * 0.72f)
    }
    Canvas(bitmap).drawPath(path, paint)
    return bitmap
}
