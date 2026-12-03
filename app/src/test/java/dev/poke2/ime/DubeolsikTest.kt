package dev.poke2.ime

import dev.badalab.yeonfeel.hangul.HangulComposer
import org.junit.Assert.*
import org.junit.Test

class DubeolsikTest {
    private val state = KeyboardState().apply { language(true) }
    private fun jamo(key: Char): Char {
        if (key.isUpperCase()) state.toggle()
        val id = key.lowercaseChar().toString()
        return state.label(id).single().also { state.afterCommit(id,true) }
    }

    @Test fun wordsFromKeyboardStrokes() {
        val cases = mapOf("dkssudgktpdy" to "안녕하세요", "gksrmf" to "한글", "eogksalsrnr" to "대한민국",
            "rkatkgkqslek" to "감사합니다", "gkrry" to "학교", "dl frek".replace(" ","") to "읽다",
            "dkswek" to "앉다", "rkqtdl" to "값이", "ekfrdl" to "닭이", "Rhcdl" to "꽃이",
            "rhoscksgdkdy" to "괜찮아요", "rhkdlf" to "과일", "dmltk" to "의사",
            "EhrEhrgkek" to "똑똑하다", "Tkdwkdma" to "쌍자음",
            "r" to "ㄱ", "k" to "ㅏ", "rr" to "ㄱㄱ", "kk" to "ㅏㅏ", "hk" to "ㅘ",
            "O" to "ㅒ", "P" to "ㅖ", "ekfrk" to "달가")
        for ((keys, expected) in cases) {
            val core = HangulComposer()
            val text = buildString {
                keys.forEach { append(core.input(jamo(it)).commit) }
                append(core.flush())
            }
            assertEquals(keys,expected,text)
            assertFalse(core.isComposing)
        }
    }

    @Test fun reverseKeystrokesAndClear() {
        for ((keys, sequence) in mapOf("gks" to listOf("하","ㅎ",""), "rkqt" to listOf("갑","가","ㄱ",""),
                                        "rhk" to listOf("고","ㄱ",""))) {
            val core = HangulComposer()
            keys.forEach { core.input(jamo(it)) }
            assertEquals(sequence,sequence.map { core.backspace()!!.composing })
            assertNull(core.backspace())
        }
    }

    @Test fun sameKeyBoxesInBothLanguagesAndShiftStates() {
        val ids = "qwertyuiopasdfghjklzxcvbnm".map(Char::toString)
        for (w in listOf(320,758,1072,1264)) {
            val original = KeyLayout.measure(w,1000)
            for (ko in listOf(false,true)) {
                state.language(ko)
                for (shift in listOf(false,true)) {
                    if (shift) state.toggle()
                    assertEquals(if (!ko) (if (shift) "Q" else "q") else (if (shift) "ㅃ" else "ㅂ"),state.label("q"))
                    assertEquals(original,KeyLayout.measure(w,1000))
                    assertEquals(26,ids.map(state::label).distinct().size)
                }
            }
        }
    }
}
