package dev.poke2.ime

import android.inputmethodservice.InputMethodService
import android.content.SharedPreferences
import android.text.InputType
import android.view.View
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo

class EnglishIme : InputMethodService() {
    private val state = KeyboardState()
    private var session: HangulSession? = null
    private val preferences by lazy { getSharedPreferences("keyboard", MODE_PRIVATE) }
    private var board: KeyboardBoard? = null
    private var addressField = false
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KoreanOptions.METHOD || key == KoreanOptions.INTERVAL) {
            val options = KoreanOptions.read(preferences)
            session?.takeIf { it.connection === currentInputConnection }?.configure(options)
            state.danmoeum = options.danmoeum
            state.reset()
            board?.clearTouches()
            board?.refreshLabels()
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferences.registerOnSharedPreferenceChangeListener(settingsListener)
    }

    override fun onCreateInputView(): View =
        KeyboardBoard(this, state, ::onKey, ::selectKoreanMethod).also { board = it }

    private fun selectKoreanMethod(compact: Boolean) {
        if (!state.allowsKorean) return
        val active = session?.takeIf { it.connection === currentInputConnection } ?: return
        active.finish()
        state.symbols(0)
        state.language(true)
        preferences.edit().apply {
            putBoolean(KoreanOptions.METHOD, compact)
            if (!addressField) putBoolean("korean", true)
        }.apply()
        board?.refreshLabels()
    }

    private var consumedMenuBack = false

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && (consumedMenuBack || board?.dismissPicker() == true)) {
            consumedMenuBack = true
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && consumedMenuBack) {
            consumedMenuBack = false
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onStartInput(attribute: EditorInfo, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        val resumeAddressLanguage = restarting && session != null && addressField && state.korean
        closeSession()
        addressField = (attribute.inputType and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION)) ==
            (InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
        state.symbols(0)
        state.numberPad = NumberPad.forEditor(attribute.inputType)
        state.allowsKorean = allowsHangul(attribute.inputType)
        state.language(state.allowsKorean && if (addressField) resumeAddressLanguage else preferences.getBoolean("korean", false))
        val options = KoreanOptions.read(preferences)
        state.danmoeum = options.danmoeum
        session = currentInputConnection?.let {
            HangulSession(it, attribute.initialSelStart, attribute.initialSelEnd).apply { configure(options) }
        }
        board?.refreshLabels()
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        board?.enterLabel = when {
            info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0 -> "Enter"
            info.actionLabel != null -> info.actionLabel.toString()
            else -> when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
                EditorInfo.IME_ACTION_SEARCH -> "Search"
                EditorInfo.IME_ACTION_DONE -> "Done"
                EditorInfo.IME_ACTION_GO -> "Go"
                EditorInfo.IME_ACTION_NEXT -> "Next"
                EditorInfo.IME_ACTION_PREVIOUS -> "Prev"
                EditorInfo.IME_ACTION_SEND -> "Send"
                else -> "Enter"
            }
        }
    }

    private fun onKey(key: String, downTime: Long) {
        val connection = currentInputConnection ?: return
        val active = session?.takeIf { it.connection === connection } ?: return
        val editor = Editor(connection, currentInputEditorInfo ?: return)
        val oldLanguage = state.korean
        val oldShift = state.shifted
        val oldCaps = state.caps
        val oldPage = state.symbolPage
        when (key) {
            KeyLayout.SHIFT -> state.toggle()
            KeyLayout.LANGUAGE -> if (state.allowsKorean) {
                active.finish()
                state.symbols(0)
                state.language(!state.korean)
                if (!addressField) preferences.edit().putBoolean("korean", state.korean).apply()
            }
            KeyLayout.SYMBOLS -> {
                active.finish()
                state.symbols(if (oldPage == 0) 1 else 0)
            }
            KeyLayout.PAGE -> state.symbols(if (oldPage == 1) 2 else 1)
            KeyLayout.DELETE -> active.backspace(editor)
            KeyLayout.ENTER -> {
                active.finish()
                editor.enter()
            }
            KeyLayout.SPACE -> active.direct(" ", editor)
            else -> {
                val label = state.label(key)
                val ok = if (state.korean && key.length == 1 && key[0] in 'a'..'z')
                    active.letter(label.single(), downTime) else active.direct(label, editor)
                state.afterCommit(key, ok)
            }
        }
        if (oldShift != state.shifted || oldCaps != state.caps || oldPage != state.symbolPage || oldLanguage != state.korean) board?.refreshLabels()
    }

    override fun onUpdateSelection(oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
                                   candidatesStart: Int, candidatesEnd: Int) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        session?.takeIf { it.connection === currentInputConnection }
            ?.selection(newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    }

    private fun closeSession() {
        session?.detach(session?.connection === currentInputConnection)
        session = null
        resetView()
    }

    private fun resetView() {
        session?.takeIf { it.connection === currentInputConnection }?.finish()
        board?.clearTouches()
        state.reset()
        board?.refreshLabels()
    }

    override fun onWindowHidden() { resetView(); super.onWindowHidden() }
    override fun onFinishInputView(finishingInput: Boolean) { resetView(); super.onFinishInputView(finishingInput) }
    override fun onFinishInput() { closeSession(); super.onFinishInput() }
    override fun onDestroy() {
        preferences.unregisterOnSharedPreferenceChangeListener(settingsListener)
        closeSession()
        board = null
        super.onDestroy()
    }

    private fun allowsHangul(type: Int): Boolean {
        if (type and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return false
        return when (type and InputType.TYPE_MASK_VARIATION) {
            InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> false
            else -> true
        }
    }
}
