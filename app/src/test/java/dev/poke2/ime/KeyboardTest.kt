package dev.poke2.ime

import org.junit.Assert.*
import org.junit.Test

class KeyboardTest {
    @Test fun referenceGeometry() {
        val board = KeyLayout.measure(1072, 1448)
        assertEquals(482, board.height)
        val positions = board.keys.associateBy { it.id }
        assertEquals(KeyBox("q",16,103,94,86), positions["q"])
        assertEquals(KeyBox("a",69,198,94,86), positions["a"])
        assertEquals(KeyBox("z",174,293,94,86), positions["z"])
        assertEquals(KeyBox(".",751,388,94,86), positions["."])
        assertEquals(44, board.keys.size)
    }

    @Test fun visibleBoundsAreExactAtDifferentSizes() {
        for (w in listOf(240,320,571,720,758,1072,1200,1264,1448,1920)) {
            for (limit in listOf(180, 420, 1000)) {
                val board = KeyLayout.measure(w, limit)
                val boxes = board.keys
                assertEquals(KeyLayout.ids, boxes.map { it.id })
                assertTrue(board.height <= limit)
                val chars = boxes.filter { it.id.length == 1 }
                assertEquals(1, chars.map { it.width to it.height }.distinct().size)
                for (b in boxes) {
                    assertTrue(b.width > 0 && b.height > 0 && b.x >= 0 && b.y >= 0 &&
                            b.right <= w && b.bottom <= board.height)
                    val target = b.id
                    assertEquals(target, board.hit(b.x.toFloat(), b.y.toFloat()))
                    assertEquals(target, board.hit(b.right - .01f,b.bottom - .01f))
                    assertEquals(target, board.hit(b.x + b.width / 2f,b.y + b.height / 2f))
                    assertNull(board.hit(b.right.toFloat(), b.y.toFloat()))
                    assertNull(board.hit(b.x.toFloat(), b.bottom.toFloat()))
                    for (other in boxes.filter { it !== b })
                        assertFalse(b.x < other.right && b.right > other.x && b.y < other.bottom && b.bottom > other.y)
                }
                assertNull(board.hit(0f,0f))
                assertNull(board.hit(0f,boxes.first().y.toFloat()))
                assertNull(board.hit((w-1).toFloat(),boxes.first().y.toFloat()))
            }
        }
    }

    @Test fun staggerAndFunctionRowsScaleTogether() {
        for (width in listOf(240, 320, 571, 720, 758, 1072, 1200, 1264, 1448, 1920)) {
            val rows = KeyLayout.measure(width, 1000).keys.groupBy { it.y }.values.toList()
            val q = rows[1].first()
            val pitch = rows[1][1].x - q.x
            val gap = pitch - q.width
            assertTrue(kotlin.math.abs(rows[2].first().x - q.x - .5 * pitch) <= .5)
            assertTrue(kotlin.math.abs(rows[3][1].x - q.x - 1.5 * pitch) <= .5)
            assertEquals(listOf("Shift","z","x","c","v","b","n","m","Delete"), rows[3].map { it.id })
            assertTrue(kotlin.math.abs(rows[3].first().width - rows[3].last().width) <= 1)
            assertEquals(listOf("Symbols","Language",",","Space",".","Enter"), rows[4].map { it.id })
            assertEquals(listOf(1,1,1,4,1,2).map { it * pitch - gap }, rows[4].map { it.width })
        }
    }

    @Test fun oneShotShiftNeverChangesGeometry() {
        val state = KeyboardState()
        val original = KeyLayout.measure(1072,1000)
        state.toggle()
        assertEquals("Q",state.label("q"))
        state.afterCommit("q",false)
        assertTrue(state.shifted)
        state.afterCommit("1",true)
        assertTrue(state.shifted)
        state.afterCommit("q",true)
        assertEquals("q",state.label("q"))
        assertEquals(original,KeyLayout.measure(1072,1000))
    }

    @Test fun crossedReleasesCancelAndRepeat() {
        val output = mutableListOf<String>()
        val bars = mutableSetOf<String>()
        val touches = TouchSequence({ key, down, _ -> if (down) bars.add(key) else bars.remove(key) },
            { key, _ -> output.add(key) })
        touches.down(0,"a"); touches.down(1,"b"); touches.up(1,"b")
        assertTrue(output.isEmpty()); touches.up(0,"a")
        assertEquals(listOf("a","b"),output)
        touches.down(0,"q"); touches.move(0,null); touches.up(0,"q")
        touches.down(0,null); touches.up(0,"w")
        repeat(20) { touches.down(0,"z"); touches.up(0,"z") }
        assertEquals(listOf("a","b") + List(20) { "z" },output)
        assertTrue(bars.isEmpty())
        touches.down(0,"s"); touches.clear(); touches.up(0,"s")
        assertEquals(22,output.size)
    }
}
