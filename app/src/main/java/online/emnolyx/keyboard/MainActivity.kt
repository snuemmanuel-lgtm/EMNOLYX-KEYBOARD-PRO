package online.emnolyx.keyboard

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var micStatus: TextView

    private data class ThemeInfo(val name: String, val key: String, val color: Int)
    private val themes = listOf(
        ThemeInfo("Royal Gold", "gold", Color.rgb(247, 231, 65)),
        ThemeInfo("Neon Purple", "purple", Color.rgb(125, 63, 190)),
        ThemeInfo("Blue Crystal", "blue", Color.rgb(28, 104, 174)),
        ThemeInfo("Love Pink", "love", Color.rgb(205, 70, 124)),
        ThemeInfo("Classic White", "light", Color.rgb(244, 246, 249)),
        ThemeInfo("Midnight Black", "black", Color.rgb(52, 55, 62)),
        ThemeInfo("Emerald Green", "emerald", Color.rgb(48, 211, 112)),
        ThemeInfo("Sunset Orange", "sunset", Color.rgb(232, 104, 43)),
        ThemeInfo("Crystal Cyan", "crystal", Color.rgb(74, 215, 224)),
        ThemeInfo("Rose Gold", "rose", Color.rgb(226, 153, 181)),
        ThemeInfo("Falling Hearts", "love_falling", Color.rgb(235, 65, 112)),
        ThemeInfo("Rising Hearts", "love_rising", Color.rgb(255, 105, 160)),
        ThemeInfo("Purple Glow", "love_purple", Color.rgb(160, 90, 220)),
        ThemeInfo("Rose Romance", "love_rose", Color.rgb(240, 125, 165)),
        ThemeInfo("Golden Love", "love_gold", Color.rgb(235, 180, 55))
    )
    private val languages = listOf(
        "English (UK)" to "en-GB", "Kinyarwanda" to "rw-RW", "Français" to "fr-FR", "Kiswahili" to "sw-KE"
    )
    private val translateLanguages = listOf(
        "English" to "en", "Kinyarwanda" to "rw", "Français" to "fr", "Kiswahili" to "sw"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (intent.getBooleanExtra("show_microphone", false)) requestMicrophonePermission()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { isFillViewport = true; overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(24))
            setBackgroundColor(Color.rgb(8, 10, 17))
        }

        content.addView(TextView(this).apply {
            text = "EMNOLYX"; textSize = 27f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.rgb(255, 207, 55)); gravity = Gravity.CENTER
        })
        content.addView(TextView(this).apply {
            text = "KEYBOARD PRO  •  VERSION 3.0.0"; textSize = 11f; letterSpacing = .12f
            setTextColor(Color.rgb(182, 191, 208)); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(14))
        })
        status = TextView(this).apply {
            textSize = 12f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = rounded(Color.rgb(28, 33, 45), Color.rgb(74, 84, 104), 10)
            setPadding(dp(10), dp(12), dp(10), dp(12))
        }
        content.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(15) })

        section(content, "GET STARTED", "Tangira gukoresha EMNOLYX Keyboard")
        actionRow(content, "⌨", "Enable keyboard", "Fungura Android keyboard settings") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        actionRow(content, "✓", "Select EMNOLYX", "Hitamo EMNOLYX nk'iyo wandikishaho") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }

        section(content, "KEYBOARD THEME", "Hitamo ibara rihita rihindura keys zose")
        val themeButton = TextView(this).apply {
            text = "🎨  Choose Keyboard Theme     ▾"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(42, 49, 64), Color.rgb(105, 120, 145), 9)
            setPadding(dp(10), dp(13), dp(10), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { showThemePicker() }
        }
        content.addView(themeButton, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(10)
        })

        section(content, "KEYBOARD SIZE", "Hindura uburebure n'ubugari bwa keyboard")
        addSlider(content, "Keyboard height", 240, 370, prefs.getInt("keyboard_height_dp", 286), "dp") { value ->
            prefs.edit().putInt("keyboard_height_dp", value).apply(); updateStatus()
        }
        addSlider(content, "Keyboard width", 80, 100, prefs.getInt("keyboard_width_percent", 100), "%") { value ->
            prefs.edit().putInt("keyboard_width_percent", value).apply(); updateStatus()
        }

        section(content, "KEY FONT SIZE", "Kongera cyangwa ugabanye inyuguti ziri kuri keys")
        addSlider(content, "Letter size", 10, 25, prefs.getInt("key_font_size_sp", 18).coerceIn(10, 25), "sp") { value ->
            prefs.edit().putInt("key_font_size_sp", value).apply(); updateStatus()
        }

        section(content, "LANGUAGE & VOICE", "Hitamo ururimi rwo kwandika no kuvuga")
        val languageSpinner = makeSpinner(languages, prefs.getString("keyboard_language", "en-GB") ?: "en-GB") { value ->
            prefs.edit().putString("keyboard_language", value).apply(); updateStatus()
        }
        content.addView(languageSpinner, LinearLayout.LayoutParams(-1, dp(48)))
        section(content, "TRANSLATE INTO", "Hitamo ururimi Google Translate izahinduramo")
        val translateSpinner = makeSpinner(translateLanguages, prefs.getString("translate_language", "en") ?: "en") { value ->
            prefs.edit().putString("translate_language", value).apply()
        }
        content.addView(translateSpinner, LinearLayout.LayoutParams(-1, dp(48)))
        actionRow(content, "◖", "Enable microphone", "Emerera voice typing gukoresha microphone") {
            requestMicrophonePermission()
        }
        micStatus = TextView(this).apply { textSize = 10f; setTextColor(Color.rgb(160, 185, 171)); setPadding(dp(4), dp(5), dp(4), dp(8)) }
        content.addView(micStatus)

        section(content, "TYPING PREFERENCES", "Igenzure uko keyboard yitwara")
        addSwitch(content, "Key vibration", "Vibration ntoya iyo ukanze key", "haptics", true)
        addSwitch(content, "Auto-capitalization", "Inyuguti nkuru nyuma y'interuro", "auto_caps", true)
        addSwitch(content, "Love animations", "Animations zigaragara muri Love themes gusa", "love_animations", true)
        addSwitch(content, "Auto Clipboard", "Bika copied text muri Clipboard History", "auto_clipboard", false)

        content.addView(TextView(this).apply {
            text = "VOICE TYPING uses Android Speech Recognition; availability and language support depend on the speech service installed on your phone. TRANSLATE opens an online translation page. Typing and keyboard preferences are handled locally."
            textSize = 10f; setTextColor(Color.rgb(148, 158, 177)); gravity = Gravity.CENTER
            setPadding(dp(8), dp(18), dp(8), dp(8))
        })
        scroll.addView(content)
        setContentView(scroll)
        updateStatus()
        updateMicStatus()
    }

    private fun section(parent: LinearLayout, title: String, detail: String) {
        parent.addView(TextView(this).apply {
            text = title; textSize = 11f; letterSpacing = .08f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(255, 203, 57)); setPadding(dp(2), dp(17), dp(2), dp(3))
        })
        parent.addView(TextView(this).apply {
            text = detail; textSize = 10f; setTextColor(Color.rgb(144, 154, 174)); setPadding(dp(2), 0, dp(2), dp(7))
        })
    }

    private fun actionRow(parent: LinearLayout, icon: String, title: String, detail: String, action: () -> Unit) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(8), dp(5), dp(8)); isClickable = true; isFocusable = true
            setOnClickListener { action() }
        }
        row.addView(TextView(this).apply {
            text = icon; textSize = 21f; gravity = Gravity.CENTER; setTextColor(Color.rgb(255, 203, 57))
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textColumn.addView(TextView(this).apply { text = title; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        textColumn.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(156, 166, 184)); setPadding(0, dp(2), 0, 0) })
        row.addView(textColumn, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(this).apply { text = "›"; textSize = 23f; setTextColor(Color.rgb(255, 203, 57)) })
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(58)))
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(39, 44, 56)) }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun showThemePicker() {
        val names = themes.map { it.name }.toTypedArray()
        val selected = prefs.getString("theme", "gold")
        val selectedIndex = themes.indexOfFirst { it.key == selected }.coerceAtLeast(0)

        android.app.AlertDialog.Builder(this)
            .setTitle("Choose Keyboard Theme")
            .setSingleChoiceItems(names, selectedIndex) { dialog, which ->
                prefs.edit().putString("theme", themes[which].key).apply()
                dialog.dismiss()
                buildScreen()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addSlider(parent: LinearLayout, label: String, min: Int, max: Int, initial: Int, unit: String, onChange: (Int) -> Unit) {
        val wrapper = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(3), dp(7), dp(3), dp(5)) }
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val name = TextView(this).apply { text = label; textSize = 12f; setTextColor(Color.WHITE) }
        val valueView = TextView(this).apply { text = "$initial $unit"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(255, 205, 65)); gravity = Gravity.END }
        line.addView(name, LinearLayout.LayoutParams(0, -2, 1f)); line.addView(valueView)
        wrapper.addView(line)
        val slider = SeekBar(this).apply {
            this.max = max - min
            progress = (initial - min).coerceIn(0, this.max)
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(255, 193, 7))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(255, 211, 70))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(76, 82, 96))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val current = min + progress
                    valueView.text = "$current $unit"
                    if (fromUser) onChange(current)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        wrapper.addView(slider)
        parent.addView(wrapper, LinearLayout.LayoutParams(-1, dp(66)))
    }


    private fun makeSpinner(items: List<Pair<String, String>>, selectedValue: String, onSelected: (String) -> Unit): Spinner {
        val spinner = Spinner(this)
        spinner.background = rounded(Color.rgb(29, 34, 46), Color.rgb(67, 75, 91), 8)
        spinner.setPadding(dp(10), 0, dp(10), 0)
        val labels = items.map { it.first }
        val adapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, labels) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(Color.WHITE); view.textSize = 13f; view.setPadding(dp(8), dp(4), dp(8), dp(4))
                return view
            }
            override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                val view = super.getDropDownView(position, convertView, parent) as TextView
                view.setTextColor(Color.WHITE); view.textSize = 13f
                view.setBackgroundColor(Color.rgb(28, 33, 45)); view.setPadding(dp(12), dp(11), dp(12), dp(11))
                return view
            }
        }
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(items.indexOfFirst { it.second == selectedValue }.coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) {}
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                items.getOrNull(position)?.second?.let(onSelected)
            }
        }
        return spinner
    }

    private fun addSwitch(parent: LinearLayout, title: String, detail: String, key: String, default: Boolean) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(5), dp(7), dp(5), dp(7)) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(this).apply { text = title; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.WHITE) })
        col.addView(TextView(this).apply { text = detail; textSize = 10f; setTextColor(Color.rgb(156, 166, 184)); setPadding(0, dp(2), 0, 0) })
        row.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean(key, checked).apply() }
        })
        parent.addView(row, LinearLayout.LayoutParams(-1, dp(57)))
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(39, 44, 56)) }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun requestMicrophonePermission() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Microphone permission irahari. Ushobora gukoresha voice button.", Toast.LENGTH_LONG).show()
        } else {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 301)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 301) {
            Toast.makeText(this, if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) "Microphone yemerewe." else "Microphone ntiyemerewe.", Toast.LENGTH_LONG).show()
            updateMicStatus()
        }
    }

    private fun updateStatus() {
        if (!::status.isInitialized) return
        val theme = themes.firstOrNull { it.key == prefs.getString("theme", "gold") }?.name ?: "Royal Gold"
        val height = prefs.getInt("keyboard_height_dp", 286)
        val width = prefs.getInt("keyboard_width_percent", 100)
        val font = prefs.getInt("key_font_size_sp", 18).coerceIn(10, 25)
        status.text = "$theme   •   ${height}dp high   •   $width% width   •   ${font}sp keys\nChanges apply when keyboard is reopened."
    }

    private fun updateMicStatus() {
        if (!::micStatus.isInitialized) return
        val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        micStatus.text = if (granted) "✓ Microphone permission granted" else "Microphone permission not granted yet"
    }

    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    override fun onResume() { super.onResume(); if (::status.isInitialized) { updateStatus(); updateMicStatus() } }
}
