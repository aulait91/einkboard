package dev.poke2.ime

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection

class KeyboardState {
    var danmoeum = false
    val compactLayout get() = korean && danmoeum
    var allowsKorean = true
    var korean = false
        private set
    val languageLabel get() = if (korean) "한국어" else "English"
    fun language(useKorean: Boolean) {
        korean = useKorean
        reset()
    }
    private enum class Shift { OFF, ONCE, LOCKED }
    private var shift = Shift.OFF
    val shifted get() = shift != Shift.OFF
    val caps get() = shift == Shift.LOCKED
    fun reset() { shift = Shift.OFF }
    var symbolPage = 0
        private set
    var numberPad = NumberPad.NONE
    fun toggle() {
        shift = when (shift) {
            Shift.OFF -> Shift.ONCE
            Shift.ONCE -> if (korean) Shift.OFF else Shift.LOCKED
            Shift.LOCKED -> Shift.OFF
        }
    }
    fun symbols(page: Int) {
        symbolPage = page
        reset()
    }
    fun label(key: String): String {
        if (symbolPage != 0 && key in SymbolKeys.slots) return SymbolKeys.label(key, symbolPage)
        if (key.length != 1) return key
        val i = "qwertyuiopasdfghjklzxcvbnm".indexOf(key[0])
        if (i < 0) return key
        if (!korean) return if (shifted) key.uppercase() else key
        val row = if (shifted) "ㅃㅉㄸㄲㅆㅛㅕㅑㅒㅖ" else "ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔ"
        return (row + "ㅁㄴㅇㄹㅎㅗㅓㅏㅣㅋㅌㅊㅍㅠㅜㅡ")[i].toString()
    }
    fun afterCommit(key: String, success: Boolean) {
        if (!caps && success && key.length == 1 && key[0] in 'a'..'z') reset()
    }
}

/** Direct text and editor-defined actions outside the composing span. */
class Editor(private val connection: InputConnection, private val info: EditorInfo) {
    fun commit(text: String) = connection.commitText(text, 1)

    fun delete(): Boolean {
        // Let the editor delete its own selection / grapheme without reading surrounding text.
        return keyPair(KeyEvent.KEYCODE_DEL)
    }

    fun enter(): Boolean {
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        if (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION == 0) {
            if (info.actionLabel != null && connection.performEditorAction(info.actionId)) return true
            if (action in EditorInfo.IME_ACTION_GO..EditorInfo.IME_ACTION_PREVIOUS &&
                connection.performEditorAction(action)) return true
        }
        return if (info.inputType == 0) keyPair(KeyEvent.KEYCODE_ENTER) else commit("\n")
    }

    private fun keyPair(code: Int): Boolean {
        val down = connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        val up = connection.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        return down && up
    }
}
