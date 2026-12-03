package dev.poke2.ime

import android.view.inputmethod.InputConnection
import dev.badalab.yeonfeel.hangul.HangulComposer

/** One editor connection. Only the current syllable and selection offsets live here. */
internal class HangulSession(val connection: InputConnection, start: Int, end: Int) {
    private val core = HangulComposer()
    private var cursor = minOf(start, end)
    private var spanStart = -1
    private data class Position(val cursor: Int, val start: Int, val end: Int)
    private val pending = ArrayDeque<Position>()

    private fun expect(at: Int, start: Int = -1, end: Int = -1) {
        cursor = at
        if (at < 0) return
        val update = Position(at, start, end)
        if (pending.lastOrNull() != update) pending.addLast(update)
        if (pending.size > 32) pending.removeFirst()
    }

    fun configure(options: KoreanOptions) {
        finish()
        core.reset()
        core.doubleTapDoubling = options.danmoeum
        core.doubleTapIotation = options.danmoeum
        core.multiTapTimeoutMs = options.repeatMs
    }

    fun letter(jamo: Char, downTime: Long = 0L) =
        render(if (core.doubleTapDoubling) core.input(jamo, downTime) else core.input(jamo))

    fun backspace(editor: Editor): Boolean {
        val change = core.backspace()
        if (change != null) return render(change)
        cursor = -1 // The editor owns selection and grapheme deletion.
        return editor.delete()
    }

    private fun render(change: HangulComposer.Result): Boolean {
        val from = if (spanStart >= 0) spanStart else cursor
        connection.beginBatchEdit()
        try {
            if ((change.commit.isNotEmpty() || change.composing.isEmpty()) &&
                !connection.commitText(change.commit, 1)) return failed()
            if (change.composing.isNotEmpty() &&
                !connection.setComposingText(change.composing, 1)) return failed()
            spanStart = if (from >= 0 && change.composing.isNotEmpty()) from + change.commit.length else -1
            val at = if (from >= 0) from + change.commit.length + change.composing.length else -1
            expect(at, spanStart, if (spanStart >= 0) at else -1)
            return true
        } finally {
            connection.endBatchEdit()
        }
    }

    private fun failed(): Boolean {
        core.reset()
        spanStart = -1
        cursor = -1
        pending.clear()
        connection.finishComposingText()
        return false
    }

    fun finish() {
        val wasComposing = core.isComposing
        core.reset()
        if (wasComposing) {
            connection.finishComposingText() // Text already lives in the editor.
            expect(cursor)
        }
        spanStart = -1
    }

    fun direct(text: String, editor: Editor): Boolean {
        connection.beginBatchEdit()
        try {
            finish()
            val ok = editor.commit(text)
            expect(if (ok && cursor >= 0) cursor + text.length else -1)
            return ok
        } finally {
            connection.endBatchEdit()
        }
    }

    fun selection(start: Int, end: Int, composingStart: Int, composingEnd: Int) {
        val received = Position(end, composingStart, composingEnd)
        val index = if (start == end) pending.indexOf(received) else -1
        if (index >= 0) {
            repeat(index + 1) { pending.removeFirst() }
            return
        }
        // Some editors coalesce callbacks or omit the initial selection.
        if (core.isComposing && start == end && end == composingEnd && composingStart >= 0) {
            pending.clear()
            spanStart = composingStart
            cursor = end
            return
        }
        pending.clear()
        finish()
        pending.clear()
        cursor = minOf(start, end)
    }

    fun detach(canFinish: Boolean) {
        if (canFinish) finish() else core.reset()
        pending.clear()
    }
}
