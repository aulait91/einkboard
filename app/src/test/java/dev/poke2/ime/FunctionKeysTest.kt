package dev.poke2.ime

import org.junit.Assert.*
import org.junit.Test

class FunctionKeysTest {
    @Test fun symbolCodePointsAndReturnModes() {
        val expected = listOf(
            listOf(43,215,247,61,47,95,12296,12297,91,93,33,64,35,8361,37,94,38,42,40,41,45,39,34,58,59,44,63),
            listOf(96,126,92,124,123,125,8364,163,165,36,176,8226,9675,9679,9633,9632,9828,9825,9671,9831,9734,9642,164,12298,12299,161,191)
        )
        for ((ko,short) in listOf(false to false,true to false,true to true)) {
            val s = KeyboardState().apply { language(ko); danmoeum = short }
            for (page in 1..2) {
                s.symbols(page)
                assertEquals(expected[page-1], SymbolKeys.slots.map { s.label(it).single().code })
            }
            s.symbols(0)
            assertEquals(ko,s.korean)
            assertEquals(short,s.compactLayout)
        }
    }

    @Test fun englishShiftCycleIsIndependentOfTouchTiming() {
        val s = KeyboardState()
        val touch = TouchSequence({ _,_,_ -> }) { _,_ -> s.toggle() }
        fun press(at: Long) {
            touch.down(0,KeyLayout.SHIFT,at)
            touch.up(0,KeyLayout.SHIFT)
        }
        press(100); assertTrue(s.shifted); assertFalse(s.caps)
        press(10100); assertTrue(s.caps)
        repeat(3) { assertEquals("A",s.label("a")); s.afterCommit("a",true) }
        press(10101); assertFalse(s.shifted); assertFalse(s.caps)
        press(10102); s.afterCommit("1",true); s.afterCommit(".",true)
        assertTrue(s.shifted); assertFalse(s.caps)
        s.afterCommit("a",true); assertFalse(s.shifted)
        s.toggle(); s.toggle(); s.symbols(1); assertFalse(s.shifted)
        s.symbols(0); s.toggle(); s.language(true); assertFalse(s.shifted)
        s.toggle(); assertEquals("ㄲ",s.label("r"))
        s.toggle(); assertFalse(s.caps); assertFalse(s.shifted)
        s.language(false); s.toggle(); s.toggle(); s.reset(); assertFalse(s.shifted)
    }

    @Test fun commonControlsHaveIdenticalBoxesAndTouchBoundaries() {
        val controls = listOf(KeyLayout.DELETE,KeyLayout.SYMBOLS,KeyLayout.LANGUAGE,",",KeyLayout.SPACE,".",KeyLayout.ENTER)
        for (width in listOf(240,320,571,758,1072,1264,1448,1920)) for (height in listOf(180,482,1448)) {
            val base = KeyLayout.measure(width,height)
            for (compact in listOf(false,true)) for (symbols in listOf(false,true)) {
                val board = KeyLayout.measure(width,height,compact,symbols)
                assertEquals(base.height,board.height)
                for (id in controls) {
                    val box = board.keys.single { it.id == id }
                    assertEquals(base.keys.single { it.id == id },box)
                    assertEquals(id,board.hit(box.x.toFloat(),box.y.toFloat()))
                    assertEquals(id,board.hit(box.right-.1f,box.bottom-.1f))
                    assertNull(board.hit(box.x-1f,box.y.toFloat()))
                    assertNull(board.hit(box.right.toFloat(),box.y.toFloat()))
                }
            }
        }
    }

    @Test fun specialAndNumericHitBoxes() {
        for (w in listOf(240,571,758,1072,1264,1920)) for (h in listOf(180,1448)) {
            val original = KeyLayout.measure(w,h)
            for (pad in NumberPad.values()) {
                val board = KeyLayout.measure(w,h,symbols = pad == NumberPad.NONE, number = pad)
                assertEquals(original.height,board.height)
                for (k in board.keys) {
                    assertTrue(k.x>=0 && k.y>=0 && k.right<=w && k.bottom<=board.height)
                    assertEquals(k.id,board.hit(k.x.toFloat(),k.y.toFloat()))
                    assertEquals(k.id,board.hit(k.right-.1f,k.bottom-.1f))
                    assertNull(board.hit(k.right.toFloat(),k.y.toFloat()))
                    assertNull(board.hit(k.x.toFloat(),k.bottom.toFloat()))
                    assertFalse(board.keys.any { it !== k && it.x<k.right && it.right>k.x && it.y<k.bottom && it.bottom>k.y })
                }
                val common = board.keys.filter { it.id in SymbolKeys.slots || it.id in "0123456789" }
                assertEquals(1,common.map { it.width to it.height }.distinct().size)
            }
        }
    }

    @Test fun numericVariantsAndActions() {
        val variants = mapOf(2 to NumberPad.INTEGER,4098 to NumberPad.SIGNED,8194 to NumberPad.DECIMAL,
            12290 to NumberPad.SIGNED_DECIMAL,3 to NumberPad.PHONE,18 to NumberPad.PIN)
        for ((type,pad) in variants) {
            assertEquals(pad,NumberPad.forEditor(type))
            val keys = KeyLayout.measure(1072,1448,number=pad).keys.map { it.id }
            val extras = when (pad) {
                NumberPad.SIGNED -> listOf("-","+")
                NumberPad.DECIMAL -> listOf(".")
                NumberPad.SIGNED_DECIMAL -> listOf("-","+",".")
                NumberPad.PHONE -> listOf("+","*","#")
                else -> emptyList()
            }
            assertEquals((("1234567890".map { it.toString() })+extras+listOf(KeyLayout.DELETE,KeyLayout.ENTER)).toSet(),keys.toSet())
        }
    }

    @Test fun consumedRepeatDoesNotDeleteAgainOnRelease() {
        val sent = mutableListOf<String>()
        val bars = mutableListOf<Boolean>()
        val seq = TouchSequence({ _, down, _ -> bars.add(down) }) { key,_ -> sent.add(key) }
        seq.down(1,KeyLayout.DELETE); seq.consume(1); seq.consume(1); seq.up(1,KeyLayout.DELETE)
        assertTrue(sent.isEmpty()); assertEquals(listOf(true,false),bars)
        seq.down(1,KeyLayout.DELETE); seq.move(1,null); seq.up(1,KeyLayout.DELETE)
        seq.down(1,KeyLayout.DELETE); seq.clear(); seq.up(1,KeyLayout.DELETE)
        assertTrue(sent.isEmpty())
        seq.down(1,KeyLayout.DELETE); seq.up(1,KeyLayout.DELETE)
        assertEquals(listOf(KeyLayout.DELETE),sent)
    }

    @Test fun settingStepsClampAndRound() {
        assertEquals(listOf(150L,150L,300L,350L,600L),listOf(0L,150L,324L,325L,999L).map(KoreanOptions::normalize))
        assertEquals(300L,KoreanOptions().repeatMs)
    }
}
