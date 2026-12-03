package dev.poke2.ime

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class KeyboardSettings : Activity() {
    private val prefs by lazy { getSharedPreferences("keyboard", MODE_PRIVATE) }
    private lateinit var column: LinearLayout
    private lateinit var group: RadioGroup
    private lateinit var status: TextView
    private lateinit var duration: TextView
    private lateinit var minus: Button
    private lateinit var plus: Button
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> update() }
    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "키보드 설정"
        column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        setContentView(ScrollView(this).apply { addView(column) })
        heading("입력기 관리")
        status = label("")
        label("시스템에서 이 입력기를 활성화한 뒤 선택하세요. 기존 키보드로 돌아가려면 입력기 선택에서 이전에 사용하던 키보드를 고르세요.")
        button(column, "입력기 활성화 관리") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        button(column, "입력기 선택") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        heading("한국어 입력 방식")
        group = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        column.addView(group)
        listOf("두벌식","단모음").forEachIndexed { index, label ->
            group.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                setTextColor(Color.BLACK)
                setOnClickListener { prefs.edit().putBoolean(KoreanOptions.METHOD, index == 1).apply() }
            })
        }
        heading("단모음 연타 판정 시간")
        duration = label("")
        val row = LinearLayout(this)
        column.addView(row)
        minus = button(row, "−50 ms") { adjust(-50) }
        plus = button(row, "+50 ms") { adjust(50) }
        button(column, "연타 시간 기본값") { prefs.edit().remove(KoreanOptions.INTERVAL).apply() }
        heading("기본 설정")
        button(column, "두벌식 · 300 ms로 복원") {
            prefs.edit().remove(KoreanOptions.METHOD).remove(KoreanOptions.INTERVAL).apply()
        }
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 16f
        setTextColor(Color.BLACK)
        column.addView(this)
    }
    private fun heading(value: String) {
        column.addView(View(this).apply { setBackgroundColor(Color.BLACK) }, -1, dp(1))
        label(value).apply {
            setPadding(0, dp(8), 0, dp(4))
            textSize = 19f
            setTypeface(typeface, Typeface.BOLD)
        }
    }
    private fun button(parent: LinearLayout, caption: String, action: () -> Unit) = Button(this).apply {
        text = caption
        isAllCaps = false
        stateListAnimator = null
        setTextColor(Color.BLACK)
        background = GradientDrawable().apply { setColor(Color.WHITE); setStroke(dp(1), Color.BLACK) }
        setPadding(dp(12), 0, dp(12), 0)
        setOnClickListener { action() }
        parent.addView(this, LinearLayout.LayoutParams(if (parent == column) -1 else -2, dp(44)).apply {
            setMargins(0, dp(3), dp(4), dp(4))
        })
    }
    private fun adjust(delta: Long) {
        val value = KoreanOptions.read(prefs).repeatMs + delta
        prefs.edit().putLong(KoreanOptions.INTERVAL, KoreanOptions.normalize(value)).apply()
    }
    private fun update() {
        val options = KoreanOptions.read(prefs)
        group.check(group.getChildAt(if (options.danmoeum) 1 else 0).id)
        duration.text = "${options.repeatMs} ms"
        minus.isEnabled = options.repeatMs > KoreanOptions.MIN
        plus.isEnabled = options.repeatMs < KoreanOptions.MAX
        for (button in listOf(minus,plus)) button.setTextColor(if (button.isEnabled) Color.BLACK else Color.GRAY)
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val component = current?.let(ComponentName::unflattenFromString)
        status.text = "현재 기본 입력기  " + if (component == ComponentName(this, EnglishIme::class.java))
            getString(R.string.ime_label) else (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .enabledInputMethodList.firstOrNull { ComponentName.unflattenFromString(it.id) == component }
            ?.loadLabel(packageManager)?.toString().orEmpty()
    }
    override fun onResume() { super.onResume(); prefs.registerOnSharedPreferenceChangeListener(listener); update() }
    override fun onPause() { prefs.unregisterOnSharedPreferenceChangeListener(listener); super.onPause() }
    override fun onWindowFocusChanged(focus: Boolean) { super.onWindowFocusChanged(focus); if (focus && ::plus.isInitialized) update() }
}
