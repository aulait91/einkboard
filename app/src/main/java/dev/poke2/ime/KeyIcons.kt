package dev.poke2.ime

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path

/** Paths on a 24-unit grid keep action keys independent of installed symbol fonts. */
internal object KeyIcons {
    private fun shape(vararg xy: Float, closed: Boolean = false) = Path().apply {
        moveTo(xy[0], xy[1])
        for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1])
        if (closed) close()
    }

    private val shift = shape(3f,12f, 12f,3f, 21f,12f, 16f,12f, 16f,21f, 8f,21f, 8f,12f, closed=true)
    private val back = shape(2f,12f, 8f,5f, 22f,5f, 22f,19f, 8f,19f, closed=true).apply {
        moveTo(11f,9f); lineTo(17f,15f); moveTo(17f,9f); lineTo(11f,15f)
    }
    private val enter = shape(20f,5f, 20f,14f, 4f,14f).apply {
        moveTo(9f,9f); lineTo(4f,14f); lineTo(9f,19f)
    }
    private val search = Path().apply {
        addCircle(10f,10f,6f,Path.Direction.CW)
        moveTo(14.5f,14.5f); lineTo(21f,21f)
    }
    private val done = shape(3f,12f, 9f,18f, 21f,5f)
    private val go = shape(3f,12f, 20f,12f, 13f,5f).apply { moveTo(20f,12f); lineTo(13f,19f) }
    private val next = Path(go).apply { moveTo(23f,5f); lineTo(23f,19f) }
    private val send = shape(2f,3f, 22f,12f, 2f,21f, 5f,12f, closed=true).apply { moveTo(5f,12f); lineTo(15f,12f) }

    fun draw(canvas: Canvas, key: String, caption: String, selected: Boolean,
             width: Float, height: Float, paint: Paint): Boolean {
        val path = when (key) {
            KeyLayout.SHIFT -> shift
            KeyLayout.DELETE -> back
            KeyLayout.ENTER -> when (caption) {
                "Enter" -> enter
                "Search" -> search
                "Go" -> go
                "Done" -> done
                "Next", "Prev" -> next
                "Send" -> send
                else -> return false // Keep the editor's custom action label.
            }
            else -> return false
        }
        val scale = minOf(width, height) * .47f / 24f
        canvas.save()
        canvas.translate(width / 2, height / 2)
        canvas.scale(if (key == KeyLayout.ENTER && caption == "Prev") -scale else scale, scale)
        canvas.translate(-12f, -12f)
        paint.style = if (selected) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        paint.strokeJoin = Paint.Join.ROUND
        canvas.drawPath(path, paint)
        if (key == KeyLayout.SHIFT && caption == "Caps Lock") canvas.drawLine(5f, 25f, 19f, 25f, paint)
        canvas.restore()
        paint.style = Paint.Style.FILL
        return true
    }
}
