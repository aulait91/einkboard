package dev.poke2.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.roundToInt

internal object FeedbackStyle {
    const val MINIMUM_MS = 60L
    const val BAR_HEIGHT = 4f   // reference pixels for a 100px-wide letter
}

internal class KeyFace(context: Context, val key: String, private val click: (String) -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val face = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private var began = 0L
    private var bar = false
    private var activeShift = false
    private var caption = key
    private var unit = 1f
    private val erase = Runnable { showBar(false) }

    init {
        isEnabled = true
        isClickable = isEnabled
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = caption
    }

    fun setScale(value: Float) {
        if (unit != value) { unit = value; invalidate() }
    }

    fun caption(value: String, shift: Boolean) {
        if (caption == value && activeShift == shift) return
        caption = value
        activeShift = shift
        contentDescription = if (shift && value == "Shift") "Shift on" else value
        invalidate()
    }

    fun feedback(down: Boolean, cancel: Boolean) {
        if (!down && !bar) return
        if (bar) removeCallbacks(erase)
        if (down) {
            began = SystemClock.uptimeMillis()
            showBar(true)
        } else if (bar) {
            val delay = began + FeedbackStyle.MINIMUM_MS - SystemClock.uptimeMillis()
            if (cancel || delay <= 0) showBar(false) else postDelayed(erase, delay)
        }
    }

    private fun showBar(value: Boolean) {
        if (bar != value) { bar = value; invalidate() }
    }

    override fun performClick(): Boolean {
        if (!isEnabled) return false
        super.performClick()
        click(key)
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Button"
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val inset = maxOf(1f, unit * 2f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = inset
        // Icon paths also use this Paint. Set the approved border join on the first draw.
        paint.strokeJoin = when (key) {
            KeyLayout.SHIFT, KeyLayout.DELETE, KeyLayout.ENTER -> Paint.Join.ROUND
            else -> Paint.Join.MITER
        }
        paint.color = if (isEnabled) Color.BLACK else Color.GRAY
        canvas.drawRect(inset / 2, inset / 2, w - inset / 2, h - inset / 2, paint)
        paint.style = Paint.Style.FILL
        if (!KeyIcons.draw(canvas, key, caption, activeShift, w, h, paint)) {
            drawLabel(canvas, w, h)
        }
        if (bar) canvas.drawRect(6 * unit, 5 * unit, w - 6 * unit,
            (5 + FeedbackStyle.BAR_HEIGHT) * unit, paint)
    }

    private fun drawLabel(canvas: Canvas, w: Float, h: Float) {
        val isCharacter = key.length == 1 || key in SymbolKeys.slots
        val sp = if (isCharacter) 20f else 15f
        paint.typeface = face
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = minOf(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp,
            resources.displayMetrics), h * .57f)
        val measured = paint.measureText(caption)
        if (measured > w - 8 * unit) paint.textSize *= (w - 8 * unit).coerceAtLeast(1f) / measured
        val baseline = (h - paint.ascent() - paint.descent()) / 2
        canvas.drawText(caption, w / 2, baseline, paint)

    }
}

internal class KeyboardBoard(context: Context, private val state: KeyboardState,
                             private val onKey: (String, Long) -> Unit,
                             private val selectMethod: (Boolean) -> Unit) : ViewGroup(context) {
    private var compact = state.compactLayout
    private var displayedPage = state.symbolPage
    private val symbols get() = displayedPage != 0
    private var numeric = state.numberPad
    private var layoutData = KeyLayout(emptyList(), 0)
    private val faces = KeyLayout.allIds.associateWith { id ->
        KeyFace(context, id) { onKey(it, SystemClock.uptimeMillis()) }
    }
    private val strokes = TouchSequence({ key, down, cancel -> faces.getValue(key).feedback(down, cancel) }, onKey)
    private val picker = MethodPicker(context, ::choose)
    private var holdPointer = -1
    private var deletePointer = -1
    private val repeatDelete = object : Runnable {
        override fun run() {
            if (deletePointer < 0 || !isShown) return
            strokes.consume(deletePointer)
            onKey(KeyLayout.DELETE, SystemClock.uptimeMillis())
            if (deletePointer >= 0) postDelayed(this, DELETE_INTERVAL_MS)
        }
    }
    private fun stopDelete() {
        deletePointer = -1
        removeCallbacks(repeatDelete)
    }
    private var menuPointer = -1
    private var openingGesture = false
    private val openAfterHold = Runnable { openPicker(holdPointer) }

    private fun choose(compact: Boolean) {
        dismissPicker()
        selectMethod(compact)
    }

    private fun cancelHold() {
        removeCallbacks(openAfterHold)
        holdPointer = -1
    }

    private fun openPicker(pointer: Int): Boolean {
        if (!state.allowsKorean || !isShown) return false
        cancelHold()
        strokes.clear()
        faces.values.forEach {
            it.feedback(false, true)
            it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        menuPointer = pointer
        openingGesture = pointer >= 0
        picker.display(state.danmoeum)
        return true
    }

    fun dismissPicker(): Boolean {
        if (picker.visibility != VISIBLE) return false
        picker.visibility = GONE
        faces.values.forEach { it.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES }
        menuPointer = -1
        openingGesture = false
        return true
    }

    var enterLabel = "Enter"
        set(value) { field = value; refreshLabels() }

    init {
        setBackgroundColor(Color.WHITE)
        layoutDirection = LAYOUT_DIRECTION_LTR
        faces.values.forEach { addView(it) }
        addView(picker)
        faces.getValue(KeyLayout.LANGUAGE).setOnLongClickListener { openPicker(-1) }
        refreshLabels()
    }

    fun refreshLabels() {
        val geometryChanged = compact != state.compactLayout ||
            symbols != (state.symbolPage != 0) || numeric != state.numberPad
        if (compact != state.compactLayout || displayedPage != state.symbolPage || numeric != state.numberPad) {
            displayedPage = state.symbolPage
            numeric = state.numberPad
            compact = state.compactLayout
            clearTouches()
            // Both symbol pages use the same key IDs, positions and hit boxes.
            if (geometryChanged) {
                layoutData = KeyLayout(emptyList(), 0)
                requestLayout()
            }
        }
        faces.forEach { (key, view) ->
            if (key == KeyLayout.LANGUAGE) {
                view.isEnabled = state.allowsKorean
                view.isClickable = view.isEnabled
            }
            val label = when (key) {
                KeyLayout.ENTER -> enterLabel
                KeyLayout.DELETE -> "Backspace"
                KeyLayout.SYMBOLS -> if (!symbols) "!?#" else if (state.korean) "가" else "ABC"
                KeyLayout.PAGE -> "${state.symbolPage}/2"
                KeyLayout.SHIFT -> if (state.caps) "Caps Lock" else "Shift"
                KeyLayout.LANGUAGE -> "한/영"
                KeyLayout.SPACE -> state.languageLabel
                else -> state.label(key)
            }
            view.caption(label, key == KeyLayout.SHIFT && state.shifted)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val dm = resources.displayMetrics
        val available = (resources.configuration.screenHeightDp * dm.density * .55f).roundToInt()
        val limit = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) available
                    else minOf(available, MeasureSpec.getSize(heightMeasureSpec))
        val next = KeyLayout.measure(w, limit, compact, symbols, numeric)
        if (next != layoutData) clearTouches()
        layoutData = next
        val visible = next.keys.mapTo(mutableSetOf()) { it.id }
        faces.forEach { (id, view) -> view.visibility = if (id in visible) VISIBLE else GONE }
        for (box in next.keys) {
            val view = faces.getValue(box.id)
            view.setScale(w / 1072f)
            view.measure(MeasureSpec.makeMeasureSpec(box.width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(box.height, MeasureSpec.EXACTLY))
        }
        if (picker.visibility == VISIBLE) {
            picker.measure(MeasureSpec.makeMeasureSpec((w * .60f).roundToInt(), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(2 * (next.keys.lastOrNull()?.height ?: 0), MeasureSpec.EXACTLY))
        }
        setMeasuredDimension(w, next.height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        for (box in layoutData.keys) faces.getValue(box.id).layout(box.x, box.y, box.right, box.bottom)
        if (picker.visibility == VISIBLE) {
            val anchor = layoutData.keys.firstOrNull { it.id == KeyLayout.LANGUAGE } ?: return
            val bottomEdge = anchor.y - (height * .02f).roundToInt()
            picker.layout(anchor.x, bottomEdge - picker.measuredHeight,
                anchor.x + picker.measuredWidth, bottomEdge)
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (picker.visibility == VISIBLE) return handlePickerTouch(event)
        val i = event.actionIndex
        fun hit(index: Int) = layoutData.hit(event.getX(index), event.getY(index))
            ?.takeIf { faces.getValue(it).isEnabled }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                cancelHold()
                stopDelete()
                val key = hit(i)
                strokes.down(event.getPointerId(i), key, event.eventTime)
                if (event.actionMasked == MotionEvent.ACTION_DOWN && key == KeyLayout.DELETE) {
                    deletePointer = event.getPointerId(i)
                    postDelayed(repeatDelete, DELETE_DELAY_MS)
                }
                if (event.actionMasked == MotionEvent.ACTION_DOWN && key == KeyLayout.LANGUAGE) {
                    holdPointer = event.getPointerId(i)
                    postDelayed(openAfterHold, ViewConfiguration.getLongPressTimeout().toLong())
                }
            }
            MotionEvent.ACTION_MOVE -> {
                fun move(id: Int, key: String?) {
                    if (id == deletePointer && key != KeyLayout.DELETE) stopDelete()
                    if (id == holdPointer && key != KeyLayout.LANGUAGE) cancelHold()
                    strokes.move(id, key)
                }
                for (t in 0 until event.historySize) for (p in 0 until event.pointerCount)
                    move(event.getPointerId(p), layoutData.hit(event.getHistoricalX(p,t), event.getHistoricalY(p,t)))
                for (p in 0 until event.pointerCount) move(event.getPointerId(p), hit(p))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(i) == deletePointer) stopDelete()
                if (event.getPointerId(i) == holdPointer) cancelHold()
                strokes.up(event.getPointerId(i), hit(i))
            }
            MotionEvent.ACTION_CANCEL -> clearTouches()
        }
        return true
    }

    private fun handlePickerTouch(event: MotionEvent): Boolean {
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                openingGesture = false
                menuPointer = event.getPointerId(index)
                picker.highlight(picker.optionAt(event.x, event.y))
            }
            MotionEvent.ACTION_MOVE -> {
                val p = event.findPointerIndex(menuPointer)
                if (p >= 0) picker.highlight(picker.optionAt(event.getX(p), event.getY(p)))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(index) == menuPointer) {
                    val choice = picker.optionAt(event.getX(index), event.getY(index))
                    if (choice != null) choose(choice)
                    else if (!openingGesture) dismissPicker() else picker.highlight(null)
                    menuPointer = -1
                    openingGesture = false
                }
            }
            MotionEvent.ACTION_CANCEL -> dismissPicker()
        }
        return true
    }

    companion object {
        internal const val DELETE_DELAY_MS = 450L
        internal const val DELETE_INTERVAL_MS = 80L
    }

    fun clearTouches() {
        stopDelete()
        cancelHold()
        dismissPicker()
        strokes.clear()
        faces.values.forEach { it.feedback(false, true) }
    }

    override fun onDetachedFromWindow() { clearTouches(); super.onDetachedFromWindow() }
}
