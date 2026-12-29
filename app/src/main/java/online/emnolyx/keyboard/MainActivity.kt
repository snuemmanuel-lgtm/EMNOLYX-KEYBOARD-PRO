package online.emnolyx.keyboard

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private lateinit var root: LinearLayout
    private lateinit var status: TextView

    private data class ThemeInfo(val name: String, val color: Int, val key: String)
    private val themes = listOf(
        ThemeInfo("Royal Gold", Color.rgb(211,157,50), "gold"),
        ThemeInfo("Neon Purple", Color.rgb(192,112,255), "purple"),
        ThemeInfo("Blue Crystal", Color.rgb(64,190,255), "blue"),
        ThemeInfo("Love Pink", Color.rgb(255,117,174), "love"),
        ThemeInfo("Classic White", Color.rgb(210,220,240), "light"),
        ThemeInfo("Midnight Black", Color.rgb(112,119,139), "black"),
        ThemeInfo("Emerald Green", Color.rgb(54,220,139), "emerald"),
        ThemeInfo("Sunset Orange", Color.rgb(255,130,65), "sunset"),
        ThemeInfo("Crystal Cyan", Color.rgb(70,220,235), "crystal"),
        ThemeInfo("Rose Gold", Color.rgb(224,135,170), "rose")
    )

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); buildScreen() }

    private fun buildScreen() {
        val bg = Color.rgb(10, 13, 24)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = rounded(Color.rgb(24, 28, 45), Color.rgb(75, 83, 112), 22)
            setPadding(dp(14), dp(16), dp(14), dp(16))
        }
        header.addView(TextView(this).apply {
            text = "✦  EMNOLYX"; textSize = 27f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(255,207,112)); gravity = Gravity.CENTER
        })
        header.addView(TextView(this).apply {
            text = "KEYBOARD STUDIO  •  VERSION 2.0"; textSize = 11f; letterSpacing = .12f
            setTextColor(Color.rgb(190,199,220)); gravity = Gravity.CENTER; setPadding(0,dp(5),0,0)
        })
        content.addView(header, LinearLayout.LayoutParams(-1, dp(105)))
        status = TextView(this).apply {
            textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = rounded(Color.rgb(29,35,55), Color.rgb(70,83,115), 15)
            setPadding(dp(10),dp(13),dp(10),dp(13))
        }
        content.addView(status, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(12) })

        section(content, "GET STARTED", "Tangira gukoresha keyboard")
        addAction(content, "⌨", "Enable EMNOLYX Keyboard", "Fungura Android keyboard settings") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        addAction(content, "✓", "Select EMNOLYX Keyboard", "Hitamo EMNOLYX nk'iyo wandikishaho") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }

        section(content, "PERSONALIZE YOUR KEYBOARD", "Hitamo uko keyboard yawe isa")
        val themeGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        themes.chunked(2).forEach { pair ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { theme -> line.addView(themeCard(theme), LinearLayout.LayoutParams(0, dp(66), 1f).apply { setMargins(dp(3),dp(3),dp(3),dp(3)) }) }
            if (pair.size == 1) line.addView(View(this), LinearLayout.LayoutParams(0, dp(66), 1f))
            themeGrid.addView(line)
        }
        content.addView(themeGrid)
        section(content, "KEYBOARD SIZE", "Hindura ingano y'utubuto")
        val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        modeRow.addView(modeCard("Premium", "Keys nini", "high"), LinearLayout.LayoutParams(0, dp(72), 1f).apply { rightMargin = dp(5) })
        modeRow.addView(modeCard("Compact", "Keys nto", "low"), LinearLayout.LayoutParams(0, dp(72), 1f).apply { leftMargin = dp(5) })
        content.addView(modeRow)

        section(content, "TYPING PREFERENCES", "Igenzure uko wandika")
        addSwitch(content, "Key vibration", "Vibration ntoya iyo ukanze key", "haptics", true)
        addSwitch(content, "Auto-capitalization", "Inyuguti nkuru nyuma y'interuro", "auto_caps", true)
        addAction(content, "⚙", "Choose active keyboard", "Fungura keyboard picker ya Android") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
        val privacy = TextView(this).apply {
            text = "PRIVACY FIRST\nTyping isanzwe na preferences bibikwa kuri telefone yawe. Translation, GIF search, photo backgrounds na floating mode ntibirimo muri iyi release."
            textSize = 11f; setTextColor(Color.rgb(157,169,194)); gravity = Gravity.CENTER
            setPadding(dp(12),dp(22),dp(12),dp(8))
        }
        content.addView(privacy)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1,-1))
        setContentView(root)
        updateStatus()
    }

    private fun themeCard(theme: ThemeInfo): View {
        val selected = prefs.getString("theme", "gold") == theme.key
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10),dp(8),dp(8),dp(8))
            background = rounded(if (selected) Color.rgb(43,48,69) else Color.rgb(25,30,47), if (selected) theme.color else Color.rgb(64,73,99), 14)
            isClickable = true; isFocusable = true
            setOnClickListener { prefs.edit().putString("theme",theme.key).apply(); buildScreen() }
        }
        val swatch = View(this).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(theme.color) } }
        card.addView(swatch, LinearLayout.LayoutParams(dp(17),dp(17)).apply { rightMargin = dp(8) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply { text = theme.name; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        col.addView(TextView(this).apply { text = if (selected) "✓ SELECTED" else "Tap to apply"; textSize = 9f; setTextColor(if (selected) theme.color else Color.rgb(160,171,196)) })
        card.addView(col, LinearLayout.LayoutParams(0,-2,1f))
        return card
    }

    private fun modeCard(title: String, detail: String, value: String): View {
        val selected = (prefs.getString("mode","high") ?: "high") == value
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = rounded(if (selected) Color.rgb(43,48,69) else Color.rgb(25,30,47), if (selected) Color.rgb(255,207,112) else Color.rgb(64,73,99), 15)
            setOnClickListener { prefs.edit().putString("mode",value).apply(); buildScreen() }
            addView(TextView(this@MainActivity).apply { text = (if (selected) "✓  " else "") + title; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
            addView(TextView(this@MainActivity).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(173,184,207)); setPadding(0,dp(4),0,0) })
        }
    }

    private fun section(parent: LinearLayout, label: String, detail: String) {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(3),dp(19),dp(3),dp(8)) }
        box.addView(TextView(this).apply { text = label; textSize = 11f; letterSpacing = .08f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(255,207,112)) })
        box.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(145,157,184)); setPadding(0,dp(3),0,0) })
        parent.addView(box)
    }

    private fun addAction(parent: LinearLayout, icon: String, label: String, detail: String, action: () -> Unit) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13),dp(10),dp(13),dp(10))
            background = rounded(Color.rgb(25,30,47), Color.rgb(64,73,99), 15)
            isClickable = true; isFocusable = true; setOnClickListener { action() }
        }
        val iconView = TextView(this).apply {
            text = icon; textSize = 20f; gravity = Gravity.CENTER; setTextColor(Color.rgb(255,207,112))
            background = rounded(Color.rgb(48,42,34), Color.rgb(110,86,49), 12)
        }
        card.addView(iconView, LinearLayout.LayoutParams(dp(42),dp(42)).apply { rightMargin = dp(12) })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply { text = label; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        col.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(166,178,202)); setPadding(0,dp(3),0,0) })
        card.addView(col, LinearLayout.LayoutParams(0,-2,1f))
        card.addView(TextView(this).apply { text = "›"; textSize = 25f; setTextColor(Color.rgb(255,207,112)) })
        parent.addView(card, LinearLayout.LayoutParams(-1,dp(65)).apply { bottomMargin = dp(7) })
        card.alpha = .0f; card.translationY = dp(5).toFloat(); card.animate().alpha(1f).translationY(0f).setDuration(180).start()
    }

    private fun addSwitch(parent: LinearLayout, title: String, detail: String, key: String, default: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13),dp(9),dp(9),dp(9)); background = rounded(Color.rgb(25,30,47),Color.rgb(64,73,99),15)
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply { text = title; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        col.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(166,178,202)); setPadding(0,dp(3),0,0) })
        row.addView(col,LinearLayout.LayoutParams(0,-2,1f))
        row.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(key,default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key,checked).apply() }
        })
        parent.addView(row,LinearLayout.LayoutParams(-1,dp(62)).apply { bottomMargin = dp(7) })
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val theme = themes.firstOrNull { it.key == prefs.getString("theme","gold") }?.name ?: "Royal Gold"
        val mode = if (prefs.getString("mode","high") == "low") "Compact" else "Premium"
        status.text = "YOUR KEYBOARD STYLE\n$theme   •   $mode"
    }
    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1),stroke) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    override fun onResume() { super.onResume(); if (::status.isInitialized) updateStatus() }
}
