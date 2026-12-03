package dev.poke2.ime

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

/** Two rows above the language key. The editor keeps focus while the menu is open. */
internal class MethodPicker(context: Context, private val select: (Boolean) -> Unit) : LinearLayout(context) {
    private var selectedMethod = false
    private var highlightedMethod: Boolean? = null

    init {
        orientation = VERTICAL
        val border = (resources.displayMetrics.density).toInt().coerceAtLeast(1)
        setPadding(border, border, border, border)
        setBackgroundColor(Color.BLACK)
        listOf("두벌식", "단모음").forEachIndexed { index, label ->
            addView(TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 18f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setOnClickListener { select(index == 1) }
            }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }
        visibility = GONE
    }

    fun display(compact: Boolean) {
        selectedMethod = compact
        highlightedMethod = null
        highlight(null)
        visibility = VISIBLE
    }

    fun highlight(hover: Boolean?) {
        val method = hover ?: selectedMethod
        if (highlightedMethod == method) return
        highlightedMethod = method
        for (i in 0 until childCount) {
            val row = getChildAt(i) as TextView
            val filled = (i == 1) == method
            row.isSelected = (i == 1) == selectedMethod
            row.setTextColor(if (filled) Color.WHITE else Color.BLACK)
            row.setBackgroundColor(if (filled) Color.BLACK else Color.WHITE)
        }
    }

    fun optionAt(x: Float, y: Float): Boolean? {
        if (x < left || x >= right || y < top || y >= bottom) return null
        return y - top >= getChildAt(1).top
    }
}
