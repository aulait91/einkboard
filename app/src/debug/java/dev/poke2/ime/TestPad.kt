package dev.poke2.ime

import android.app.Activity
import android.content.SharedPreferences
import android.os.Bundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.view.View

/** Debug-only, in-memory host. No persistence, surrounding-text queries or logging. */
class TestPad : Activity() {
    private val prefs by lazy { getSharedPreferences("keyboard", MODE_PRIVATE) }
    private lateinit var methods: RadioGroup
    private val methodChange = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KoreanOptions.METHOD) syncMethod()
    }

    private fun syncMethod() {
        val index = if (prefs.getBoolean(KoreanOptions.METHOD, false)) 1 else 0
        methods.check(methods.getChildAt(index).id)
    }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(methodChange)
        syncMethod()
    }

    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(methodChange)
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 10, 20, 10)
            isFocusableInTouchMode = true
        }
        setContentView(column)

        val title = TextView(this).apply { text = "한국어 입력 방식"; textSize = 20f }
        title.measure(0, 0)
        methods = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        fun method(label: String, compact: Boolean) {
            methods.addView(RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                isFocusable = false
                isSaveEnabled = false
                isChecked = prefs.getBoolean(KoreanOptions.METHOD, false) == compact
                setOnClickListener { prefs.edit().putBoolean(KoreanOptions.METHOD, compact).apply() }
            })
        }
        method("두벌식", false)
        method("단모음", true)
        column.addView(LinearLayout(this).apply {
            addView(title)
            addView(methods)
        }, LinearLayout.LayoutParams(-1, title.measuredHeight))
        val status = TextView(this).apply { text = "Ready"; isSaveEnabled = false }
        fun field(name: String, type: Int, action: Int, lines: Int = 1,
                  fieldClass: Int = InputType.TYPE_CLASS_TEXT): EditText {
            val input = EditText(this).apply {
                contentDescription = name
                hint = name
                isSingleLine = lines == 1
                inputType = fieldClass or type or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                minLines = lines
                imeOptions = action
                isSaveEnabled = false
                importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO
                setOnEditorActionListener { _, id, _ ->
                    if (action != EditorInfo.IME_ACTION_NONE && action == id) {
                        status.text = "$name action OK ($id), length ${length()}"
                        true
                    } else false
                }
            }
            column.addView(input)
            return input
        }
        val notes = field("Notes", InputType.TYPE_TEXT_FLAG_MULTI_LINE, EditorInfo.IME_ACTION_NONE, 2)
        field("Search", 0, EditorInfo.IME_ACTION_SEARCH)
        field("Go", 0, EditorInfo.IME_ACTION_GO)
        field("Password", InputType.TYPE_TEXT_VARIATION_PASSWORD, EditorInfo.IME_ACTION_DONE)
        column.addView(status)
        field("Email", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, EditorInfo.IME_ACTION_DONE)
        field("URL", InputType.TYPE_TEXT_VARIATION_URI, EditorInfo.IME_ACTION_GO)
        val numericType = intent.getIntExtra("numericType", InputType.TYPE_CLASS_NUMBER)
        field("Number", 0, EditorInfo.IME_ACTION_DONE, fieldClass = numericType)
        val controls = LinearLayout(this)
        fun button(label: String, action: () -> Unit) {
            controls.addView(Button(this).apply {
                text = label
                isFocusable = false
                setOnClickListener { action() }
            })
        }
        button("Select notes") { notes.selectAll() }
        button("Replace notes") { notes.setText("XY"); notes.setSelection(1) }
        column.addView(controls)
        column.requestFocus()
    }
}
