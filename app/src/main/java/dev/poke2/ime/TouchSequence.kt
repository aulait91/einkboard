package dev.poke2.ime

/** Completed overlapping strokes are delivered in down order, independently of painting. */
class TouchSequence(private val feedback: (String, Boolean, Boolean) -> Unit,
                    private val submit: (String, Long) -> Unit) {
    private data class Stroke(val key: String, val time: Long, var done: Boolean = false, var valid: Boolean = true)
    private val active = mutableMapOf<Int, Stroke>()
    private val ordered = ArrayDeque<Stroke>()

    fun down(pointer: Int, key: String?, time: Long = 0L) {
        if (key == null || pointer in active) return
        val stroke = Stroke(key, time)
        active[pointer] = stroke
        ordered.addLast(stroke)
        feedback(key, true, false)
    }

    fun move(pointer: Int, key: String?) {
        val stroke = active[pointer] ?: return
        if (key != stroke.key) finish(pointer, false)
    }

    fun up(pointer: Int, key: String?) = finish(pointer, active[pointer]?.key == key)

    private fun finish(pointer: Int, valid: Boolean) {
        val stroke = active.remove(pointer) ?: return
        stroke.valid = stroke.valid && valid
        stroke.done = true
        if (active.values.none { it.key == stroke.key }) feedback(stroke.key, false, !valid)
        while (ordered.firstOrNull()?.done == true) {
            val next = ordered.removeFirst()
            if (next.valid) submit(next.key, next.time)
        }
    }

    fun consume(pointer: Int) { active[pointer]?.valid = false }

    fun clear() {
        active.clear()
        ordered.clear()
    }
}
