package dev.poke2.ime

import android.view.inputmethod.InputConnection
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

/** Host-side editor contract tests. Device tests exercise real EditText and Binder. */
class HangulSessionTest {
    internal class Field(var text: String = "", var start: Int = 0, var end: Int = start) {
        var span = -1
        var spanEnd = -1
        var batches = 0
        var reject = false
        val ic = Proxy.newProxyInstance(InputConnection::class.java.classLoader, arrayOf(InputConnection::class.java)) { _,m,args ->
            when (m.name) {
                "beginBatchEdit" -> { batches++; true }
                "endBatchEdit" -> { batches--; true }
                "finishComposingText" -> { span = -1; spanEnd = -1; true }
                "commitText", "setComposingText" -> {
                    if (reject) false else {
                        val at = if (span >= 0) span else minOf(start,end)
                        val through = if (span >= 0) spanEnd else maxOf(start,end)
                        val insertion = args[0].toString()
                        text = text.replaceRange(at,through,insertion)
                        start = at + insertion.length
                        end = start
                        span = if (m.name == "setComposingText") at else -1
                        spanEnd = if (span >= 0) end else -1
                        true
                    }
                }
                else -> error("Unexpected InputConnection method: " + m.name)
            }
        } as InputConnection
        val session = HangulSession(ic,start,end)
        fun sync() = session.selection(start,end,span,spanEnd)
    }

    @Test fun coalescedAndLateOwnCallbacksKeepNextSyllable() {
        val f = Field("xy",1)
        for (j in "ㄱㅏㄴㅏ") assertTrue(f.session.letter(j))
        f.session.selection(2,2,1,2)
        f.sync()
        assertTrue(f.session.letter('ㄴ'))
        assertEquals("x가난y",f.text)
        f.session.finish()
        assertEquals(-1,f.span)
        assertEquals("x가난y",f.text)
        assertEquals(0,f.batches)
    }

    @Test fun selectionReplacementExternalResetAndDetachedConnection() {
        val f = Field("abc",1,3)
        for (j in "ㅎㅏㄴ") f.session.letter(j)
        assertEquals("a한",f.text)
        f.sync()
        f.start = 0; f.end = 1
        f.sync()
        f.session.letter('ㄱ')
        assertEquals("ㄱ한",f.text)
        f.text = "XY"; f.start = 1; f.end = 1; f.span = -1; f.spanEnd = -1
        f.sync()
        f.session.letter('ㅏ')
        assertEquals("XㅏY",f.text)
        f.session.detach(false)
        val next = Field()
        next.session.letter('ㅣ')
        assertEquals("ㅣ",next.text)
        assertEquals("XㅏY",f.text)
    }

    @Test fun editorReportedSpanAfterBoundaryBecomesAuthoritative() {
        val f = Field("x")
        // The editor adjusts its insertion point while a prior batch callback is in flight.
        f.start = 1; f.end = 1
        f.session.letter('ㅂ')
        f.sync()
        f.session.letter('ㅏ')
        f.session.letter('ㄴ')
        assertEquals("x반",f.text)
        assertEquals(0,f.batches)
    }

    @Test fun rejectedCompositionIsNotReplayedOnNextInput() {
        val f = Field()
        f.reject = true
        assertFalse(f.session.letter('ㄱ'))
        f.reject = false
        assertTrue(f.session.letter('ㅏ'))
        assertEquals("ㅏ",f.text)
        assertEquals(0,f.batches)
    }
}
