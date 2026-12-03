package dev.poke2.ime

import dev.badalab.yeonfeel.hangul.HangulComposer
import org.junit.Assert.*
import org.junit.Test

class DanmoeumTest {
    private val initials = "ㄱ ㄱㄱ ㄴ ㄷ ㄷㄷ ㄹ ㅁ ㅂ ㅂㅂ ㅅ ㅅㅅ ㅇ ㅈ ㅈㅈ ㅊ ㅋ ㅌ ㅍ ㅎ".split(" ")
    private val vowels = "ㅏ ㅐ ㅏㅏ ㅐㅐ ㅓ ㅔ ㅓㅓ ㅔㅔ ㅗ ㅗㅏ ㅗㅐ ㅗㅣ ㅗㅗ ㅜ ㅜㅓ ㅜㅔ ㅜㅣ ㅜㅜ ㅡ ㅡㅣ ㅣ".split(" ")
    private val finals = listOf("") + "ㄱ ㄱㄱ ㄱㅅ ㄴ ㄴㅈ ㄴㅎ ㄷ ㄹ ㄹㄱ ㄹㅁ ㄹㅂ ㄹㅅ ㄹㅌ ㄹㅍ ㄹㅎ ㅁ ㅂ ㅂㅅ ㅅ ㅅㅅ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ".split(" ")
    private val displayed = KeyLayout.compactRows.joinToString("").map {
        KeyboardState().apply { language(true) }.label(it.toString()).single()
    }.toSet()

    private fun type(word: String): String {
        val field = HangulSessionTest.Field()
        field.session.configure(KoreanOptions(true))
        var now = 1000L
        for (syllable in word) {
            val index = syllable - '가'
            val strokes = initials[index / 588] + vowels[index / 28 % 21] + finals[index % 28]
            now += 420 // independent syllables, fast repeats within each one
            for (key in strokes) {
                check(key in displayed)
                field.session.letter(key, now)
                now += 65
            }
        }
        field.session.finish()
        return field.text
    }

    @Test fun everyModernSyllableReachableWithVisibleKeys() {
        for (ch in '가'..'힣') assertEquals(ch.toString(),type(ch.toString()))
    }

    @Test fun intentionalWordBoundaries() {
        for (word in "학교 학교생활 학과 국가 작가 입법 진짜 아빠 오빠 까치 떡볶이 빠르다 아아 어어 읽어 달가".split(" "))
            assertEquals(word,type(word))
    }

    private fun timed(keys: String, delta: Long, limit: Long = 300): String {
        val field = HangulSessionTest.Field()
        field.session.configure(KoreanOptions(true, limit))
        keys.forEachIndexed { i,k -> field.session.letter(k, 1000 + i * delta) }
        return field.text
    }

    @Test fun everySelectableTimeoutUsesTheDownTimeBoundary() {
        for (limit in KoreanOptions.MIN..KoreanOptions.MAX step 50L) {
            assertEquals("ㄲ", timed("ㄱㄱ", limit - 1, limit))
            assertEquals("ㄱㄱ", timed("ㄱㄱ", limit, limit))
            assertEquals("ㅑ", timed("ㅏㅏ", limit - 1, limit))
            assertEquals("ㅏㅏ", timed("ㅏㅏ", limit + 1, limit))
        }
    }

    @Test fun strictRepeatWindowAndAllElevenPairs() {
        val keys = "ㄱㄷㅂㅅㅈㅏㅓㅗㅜㅐㅔ"
        keys.zip("ㄲㄸㅃㅆㅉㅑㅕㅛㅠㅒㅖ").forEach { (k,target) ->
            val pair = k.toString().repeat(2)
            assertEquals(target.toString(),timed(pair,299))
            assertEquals(pair,timed(pair,300))
            assertEquals(pair,timed(pair,301))
            assertEquals(pair,timed(pair,200,180))
        }
        assertEquals("ㄲㄱ",timed("ㄱㄱㄱ",70))
        assertEquals("ㅑㅏ",timed("ㅏㅏㅏ",70))
        assertEquals("ㄱㄴㄱ",timed("ㄱㄴㄱ",70))
        assertEquals("하꾜",timed("ㅎㅏㄱㄱㅗㅗ",65))
    }

    @Test fun compoundVowelsAndFinalMigration() {
        listOf("ㅗㅏ","ㅗㅐ","ㅗㅣ","ㅜㅓ","ㅜㅔ","ㅜㅣ","ㅡㅣ").zip("ㅘㅙㅚㅝㅞㅟㅢ".toList()).forEach { (keys,vowel) ->
            assertEquals(vowel.toString(),timed(keys,900))
        }
        assertEquals("일거",timed("ㅇㅣㄹㄱㅓ",70))
    }

    @Test fun originalBackspaceGranularity() {
        fun sequence(keys: String): List<String> {
            val c = HangulComposer().apply { doubleTapDoubling = true; doubleTapIotation = true }
            keys.forEachIndexed { i,k -> c.input(k, i * 65L) }
            return generateSequence { c.backspace()?.composing }.toList()
        }
        assertEquals(listOf(""), sequence("ㄱㄱ"))
        assertEquals(listOf("ㅏ",""), sequence("ㅏㅏ"))
        assertEquals(listOf("갑","가","ㄱ",""), sequence("ㄱㅏㅂㅅ"))
        assertEquals(listOf("고","ㄱ",""), sequence("ㄱㅗㅏ"))
        assertEquals(listOf("가","ㄱ",""), sequence("ㄱㅏㄱㄱ"))
    }

    @Test fun switchingOrMovingWhileComposingEndsRepeat() {
        val f = HangulSessionTest.Field()
        f.session.configure(KoreanOptions(true))
        f.session.letter('ㄱ',1000)
        f.session.configure(KoreanOptions(false))
        f.session.letter('ㄱ',1050)
        f.session.letter('ㄱ',1100)
        assertEquals("ㄱㄱㄱ",f.text)
        f.session.configure(KoreanOptions(true))
        f.session.letter('ㅏ',1150)
        f.sync()
        f.start = 0; f.end = 0
        f.sync()
        f.session.letter('ㅏ',1200)
        assertEquals("ㅏㄱㄱㄱㅏ",f.text)
        f.session.finish()
        f.session.letter('ㅏ',1250)
        assertEquals("ㅏㅏㄱㄱㄱㅏ",f.text)
    }

    @Test fun queuedTouchesKeepPressTimesEvenWhenReleasedInReverseOrder() {
        val submitted = mutableListOf<Pair<String,Long>>()
        val touches = TouchSequence({ _,_,_ -> }) { key, time -> submitted.add(key to time) }
        touches.down(1,"r",1000)
        touches.down(2,"r",1299)
        touches.up(2,"r")
        assertTrue(submitted.isEmpty())
        touches.up(1,"r")
        assertEquals(listOf("r" to 1000L,"r" to 1299L),submitted)
    }

    @Test fun languageToggleReturnsToTheSelectedMethod() {
        val state = KeyboardState()
        assertFalse(state.danmoeum)
        for (selected in listOf(true,false,true)) {
            state.danmoeum = selected
            state.language(true)
            assertEquals(selected,state.compactLayout)
            state.language(false)
            assertFalse(state.compactLayout)
            state.language(true)
            assertEquals(selected,state.compactLayout)
        }
    }

    @Test fun geometryAndInactiveRegionsAcrossWidths() {
        for (width in listOf(240,320,571,720,758,1072,1200,1264,1448,1920)) {
            for (limit in listOf(180,420,1448)) {
                val standard = KeyLayout.measure(width,limit)
                val compact = KeyLayout.measure(width,limit,true)
                assertEquals(standard.height,compact.height)
                val rows = compact.keys.groupBy { it.y }.values.toList()
                val old = standard.keys.groupBy { it.y }.values.toList()
                assertEquals(old.first(),rows.first())
                assertEquals(old.last(),rows.last())
                if (width == 1072) {
                    assertEquals(listOf(16,121,226,331,751,856),rows.last().map { it.x })
                    assertEquals(listOf(94,94,94,409,94,199),rows.last().map { it.width })
                }
                assertFalse(compact.keys.any { it.id == KeyLayout.SHIFT })
                assertEquals(39,compact.keys.size)
                val jamo = compact.keys.filter { it.id.length == 1 && it.id[0] in 'a'..'z' }
                assertEquals(22,jamo.size)
                assertEquals(1,jamo.map { it.width to it.height }.distinct().size)
                val first = rows[1].first()
                assertEquals(rows[1].map { it.x },rows[2].map { it.x })
                val photoScale = (old[0].last().right - first.x) / 601.0
                val expected = listOf(listOf(0,77,153,229,305,381,457,534),
                    listOf(61,138,214,290,367,443))
                for ((rowIndex, reference) in listOf(1 to expected[0],3 to expected[1])) {
                    reference.forEachIndexed { i, x ->
                        assertEquals(x*photoScale,(rows[rowIndex][i].x-first.x).toDouble(),.5)
                    }
                }
                assertNull(compact.hit(first.x.toFloat(),rows[3].first().y.toFloat()))
                for (box in compact.keys) {
                    assertTrue(box.x>=0 && box.right<=width && box.y>=0 && box.bottom<=compact.height)
                    val target = box.id
                    assertEquals(target,compact.hit(box.x.toFloat(),box.y.toFloat()))
                    assertEquals(target,compact.hit(box.right-.1f,box.bottom-.1f))
                    assertNull(compact.hit(box.right.toFloat(),box.y.toFloat()))
                    assertNull(compact.hit(box.x.toFloat(),box.bottom.toFloat()))
                    assertFalse(compact.keys.any { it !== box && it.x < box.right && it.right > box.x &&
                        it.y < box.bottom && it.bottom > box.y })
                }
            }
        }
    }
}
