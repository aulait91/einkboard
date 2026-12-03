package dev.poke2.ime

import android.text.InputType

internal object SymbolKeys {
    val rows = listOf(
        listOf("+×÷=/_〈〉[]", "!@#₩%^&*()", "-'\":;,?"),
        listOf("`~\\|{}€£¥$", "°•○●□■♤♡◇♧", "☆▪¤《》¡¿")
    )
    val slots = (0 until 27).map { "symbol$it" }
    fun label(slot: String, page: Int): String {
        val index = slots.indexOf(slot)
        return rows[page - 1][index / 10][index % 10].toString()
    }
}

enum class NumberPad { NONE, INTEGER, SIGNED, DECIMAL, SIGNED_DECIMAL, PHONE, PIN;
    companion object {
        fun forEditor(type: Int): NumberPad {
            return when (type and InputType.TYPE_MASK_CLASS) {
                InputType.TYPE_CLASS_PHONE -> PHONE
                InputType.TYPE_CLASS_NUMBER -> when {
                    type and InputType.TYPE_MASK_VARIATION == InputType.TYPE_NUMBER_VARIATION_PASSWORD -> PIN
                    type and InputType.TYPE_NUMBER_FLAG_SIGNED != 0 ->
                        if (type and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0) SIGNED_DECIMAL else SIGNED
                    type and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0 -> DECIMAL
                    else -> INTEGER
                }
                else -> NONE
            }
        }
    }
}
