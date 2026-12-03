package dev.poke2.ime

import kotlin.math.roundToInt

data class KeyBox(val id: String, val x: Int, val y: Int, val width: Int, val height: Int) {
    val right get() = x + width
    val bottom get() = y + height
    fun contains(px: Float, py: Float) = px >= x && px < right && py >= y && py < bottom
}

data class KeyLayout(val keys: List<KeyBox>, val height: Int) {
    fun hit(x: Float, y: Float) = keys.firstOrNull { it.contains(x, y) }?.id

    companion object {
        const val SHIFT = "Shift"
        const val DELETE = "Delete"
        const val SPACE = "Space"
        const val ENTER = "Enter"
        const val SYMBOLS = "Symbols"
        const val LANGUAGE = "Language"
        const val PAGE = "SymbolPage"

        val ids = "1234567890qwertyuiopasdfghjkl".map(Char::toString) +
            SHIFT + "zxcvbnm".map(Char::toString) + listOf(DELETE, SYMBOLS, LANGUAGE, ",", SPACE, ".", ENTER)

        // IDs refer to the corresponding unshifted two-set jamo, not a screen column.
        val compactRows = listOf("qwerthop", "asdfgjkl", "zxcvnm")
        // Horizontal measurements of the user's 601-unit-wide reference key area.
        private val upperStarts = listOf(0, 77, 153, 229, 305, 381, 457, 534)
        private val lowerStarts = listOf(61, 138, 214, 290, 367, 443)

        val allIds = (ids + PAGE + SymbolKeys.slots + listOf("-", "+", "*", "#")).distinct()

        fun measure(width: Int, heightLimit: Int, compact: Boolean = false,
                    symbols: Boolean = false, number: NumberPad = NumberPad.NONE): KeyLayout {
            if (width < 32 || heightLimit < 15) return KeyLayout(emptyList(), 0)
            val scale = width / 1072.0
            val gap = (11 * scale).roundToInt().coerceAtLeast(1)
            val margin = (14 * scale).roundToInt()
            val keyWidth = (width - 2 * margin - 9 * gap) / 10
            val pitch = keyWidth + gap
            val left = (width - 10 * keyWidth - 9 * gap) / 2
            val vScale = minOf(scale, heightLimit / 482.0)
            val top = (8 * vScale).roundToInt()
            val rowGap = (9 * vScale).roundToInt().coerceAtLeast(1)
            val h = minOf((86 * vScale).roundToInt(), (heightLimit - 2 * top - 4 * rowGap) / 5)
            if (keyWidth < 1 || h < 1) return KeyLayout(emptyList(), 0)
            val boxes = mutableListOf<KeyBox>()
            fun add(id: String, x: Int, row: Int, w: Int = keyWidth) {
                boxes += KeyBox(id, x, top + row * (h + rowGap), w, h)
            }
            fun row(chars: String, index: Int, start: Int) {
                chars.forEachIndexed { i, c -> add(c.toString(), start + i * pitch, index) }
            }
            val totalHeight = top * 2 + 5 * h + 4 * rowGap
            if (number != NumberPad.NONE) {
                val usable = 10 * keyWidth + 9 * gap
                val cell = (usable - 3 * gap) / 4
                val tall = (totalHeight - 2 * top - 3 * rowGap) / 4
                fun numberKey(id: String, column: Int, r: Int) {
                    boxes += KeyBox(id, left + column * (cell + gap), top + r * (tall + rowGap), cell, tall)
                }
                "123456789".forEachIndexed { i, c -> numberKey(c.toString(), i % 3, i / 3) }
                numberKey("0", 1, 3)
                numberKey(DELETE, 3, 0)
                numberKey(ENTER, 3, 3)
                if (number == NumberPad.SIGNED || number == NumberPad.SIGNED_DECIMAL) {
                    numberKey("-", 3, 1)
                    numberKey("+", 0, 3)
                }
                if (number == NumberPad.DECIMAL || number == NumberPad.SIGNED_DECIMAL) numberKey(".", 2, 3)
                if (number == NumberPad.PHONE) {
                    numberKey("+", 3, 1)
                    numberKey("*", 0, 3)
                    numberKey("#", 2, 3)
                }
                return KeyLayout(boxes, totalHeight)
            }
            row("1234567890", 0, left)
            val end = left + 10 * pitch - gap
            val z = left + (pitch * 1.5).roundToInt()
            if (symbols) {
                SymbolKeys.slots.forEachIndexed { i, id ->
                    add(id, (if (i < 20) left else z) + (i % 10) * pitch, 1 + i / 10)
                }
                add(PAGE, left, 3, z - left - gap)
            }
            fun span(units: Int) = ((end - left) * (units / 601.0)).roundToInt()
            if (compact && !symbols) {
                val jamoWidth = span(67)
                compactRows.forEachIndexed { rowIndex, letters ->
                    val starts = if (rowIndex == 2) lowerStarts else upperStarts
                    letters.forEachIndexed { i, key ->
                        add(key.toString(), left + span(starts[i]), rowIndex + 1, jamoWidth)
                    }
                }
            } else if (!symbols) {
                row("qwertyuiop", 1, left)
                row("asdfghjkl", 2, left + (pitch * .5).roundToInt())
                add(SHIFT, left, 3, z - left - gap)
                row("zxcvbnm", 3, z)
            }
            val deleteX = z + 7 * pitch
            add(DELETE, deleteX, 3, end - deleteX)
            add(SYMBOLS, left, 4)
            add(LANGUAGE, left + pitch, 4)
            add(",", left + 2 * pitch, 4)
            add(SPACE, left + 3 * pitch, 4, 4 * pitch - gap)
            add(".", left + 7 * pitch, 4)
            val enterX = left + 8 * pitch
            add(ENTER, enterX, 4, end - enterX)
            return KeyLayout(boxes, top * 2 + 5 * h + 4 * rowGap)
        }
    }
}
