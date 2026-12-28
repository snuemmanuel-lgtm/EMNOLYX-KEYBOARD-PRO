package online.emnolyx.keyboard

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private lateinit var status: TextView

    private val themes = linkedMapOf(
        "gold" to "Royal Gold",
        "purple" to "Neon Purple",
        "blue" to "Blue Crystal",
        "love" to "Love Pink",
        "light" to "Classic White",
        "black" to "Midnight Black",
        "emerald" to "Emerald Green",
        "sunset" to "Sunset Orange",
        "crystal" to "Crystal Cyan",
        "rose" to "Rose Gold"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val bg = Color.rgb(13, 16, 29)
        val gold = Color.rgb(255, 207, 112)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(24))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val brand = TextView(this).apply {
            text = "✦  EMNOLYX"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(gold)
            gravity = Gravity.CENTER
        }
        root.addView(brand, LinearLayout.LayoutParams(-1, dp(54)))
        val title = TextView(this).apply {
            text = "KEYBOARD STUDIO"
            textSize = 13f
            letterSpacing = .18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(title, LinearLayout.LayoutParams(-1, dp(28)))
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(205, 211, 230))
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(15), dp(10), dp(15))
        }
        root.addView(status)
        section(root, "GET STARTED")
        addAction(root, "01   Enable EMNOLYX Keyboard", "Open Android keyboard settings") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        addAction(root, "02   Select EMNOLYX Keyboard", "Choose it as your active keyboard") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        section(root, "PERSONALIZE YOUR KEYBOARD")
        val themeSpinner = Spinner(this)
        val themeNames = themes.values.toList()
        themeSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeNames)
        themeSpinner.setSelection(themes.keys.indexOf(prefs.getString("theme", "gold")).coerceAtLeast(0))
        root.addView(themeSpinner, LinearLayout.LayoutParams(-1, dp(52)))
        themeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs.edit().putString("theme", themes.keys.elementAt(position)).apply()
                updateStatus()
            }
        }
        val modeSpinner = Spinner(this)
        modeSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Premium • Larger keys", "Compact • More screen space"))
        modeSpinner.setSelection(if (prefs.getString("mode", "high") == "low") 1 else 0)
        root.addView(modeSpinner, LinearLayout.LayoutParams(-1, dp(52)))
        modeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                prefs.edit().putString("mode", if (position == 1) "low" else "high").apply()
                updateStatus()
            }
        }
        section(root, "TYPING PREFERENCES")
        addSwitch(root, "Key vibration", "Give a light vibration when typing", "haptics", true)
        addSwitch(root, "Auto-capitalization", "Capitalize the first letter after a sentence", "auto_caps", true)
        addAction(root, "Choose active keyboard", "Open the Android keyboard picker") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        val privacy = TextView(this).apply {
            text = "PRIVACY FIRST\nCore typing and saved preferences stay on this device. Translation, GIF search, photo backgrounds and floating mode are not included in this release."
            textSize = 12f
            setTextColor(Color.rgb(166, 176, 199))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(22), dp(12), dp(8))
        }
        root.addView(privacy)
        scroll.addView(root)
        setContentView(scroll)
        updateStatus()
    }

    private fun section(parent: LinearLayout, label: String) {
        val t = TextView(this).apply {
            text = label
            textSize = 11f
            letterSpacing = .12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(255, 207, 112))
            setPadding(dp(4), dp(22), dp(4), dp(8))
        }
        parent.addView(t)
    }

    private fun addAction(parent: LinearLayout, label: String, detail: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = rounded(Color.rgb(27, 32, 51), Color.rgb(66, 74, 101), 16)
            setOnClickListener { action() }
        }
        val title = TextView(this).apply { text = label; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) }
        val sub = TextView(this).apply { text = detail; textSize = 11f; setTextColor(Color.rgb(172, 182, 207)) }
        card.addView(title)
        card.addView(sub)
        parent.addView(card, LinearLayout.LayoutParams(-1, dp(64)).apply { bottomMargin = dp(8) })
    }

    private fun addSwitch(parent: LinearLayout, title: String, detail: String, key: String, default: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(8), dp(8))
            background = rounded(Color.rgb(27, 32, 51), Color.rgb(55, 64, 89), 14)
        }
        val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(TextView(this).apply { text = title; textSize = 14f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        textCol.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.LTGRAY) })
        row.addView(textCol, LinearLayout.LayoutParams(0, -2, 1f))
        val toggle = Switch(this).apply {
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        }
        row.addView(toggle)
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(62)).apply { bottomMargin = dp(8) })
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val theme = themes[prefs.getString("theme", "gold")] ?: "Royal Gold"
        val mode = if (prefs.getString("mode", "high") == "low") "Compact" else "Premium"
        status.text = "CURRENT STYLE\\n$theme  •  $mode"
    }

    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    override fun onResume() { super.onResume(); if (::status.isInitialized) updateStatus() }
}
