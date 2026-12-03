package dev.poke2.ime

import android.content.SharedPreferences

internal data class KoreanOptions(val danmoeum: Boolean = false, val repeatMs: Long = 300L) {
    companion object {
        const val METHOD = "danmoeum"
        const val INTERVAL = "repeat_interval_ms"

        const val MIN = 150L
        const val MAX = 600L
        fun normalize(value: Long) = ((value.coerceIn(MIN, MAX) + 25L) / 50L) * 50L

        fun read(prefs: SharedPreferences) = KoreanOptions(
            prefs.getBoolean(METHOD, false),
            normalize(prefs.getLong(INTERVAL, 300L))
        )
    }
}
