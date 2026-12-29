package online.emnolyx.keyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class EmnolyxImeService : InputMethodService() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private var shift = false
    private var symbols = false
    private var panel = "keys"
    private var fontStyle = "normal"

    private data class Palette(val background: Int, val foreground: Int, val key: Int, val accent: Int)
    private val themes = mapOf(
        "gold" to Palette(Color.rgb(24, 19, 12), Color.rgb(255, 222, 145), Color.rgb(55, 39, 17), Color.rgb(211, 157, 50)),
        "purple" to Palette(Color.rgb(19, 9, 37), Color.WHITE, Color.rgb(47, 24, 77), Color.rgb(192, 112, 255)),
        "blue" to Palette(Color.rgb(5, 17, 36), Color.WHITE, Color.rgb(15, 48, 82), Color.rgb(64, 190, 255)),
        "love" to Palette(Color.rgb(40, 10, 28), Color.WHITE, Color.rgb(93, 24, 52), Color.rgb(255, 117, 174)),
        "light" to Palette(Color.rgb(235, 239, 247), Color.rgb(26, 31, 45), Color.WHITE, Color.rgb(110, 125, 160)),
        "black" to Palette(Color.rgb(8, 9, 13), Color.WHITE, Color.rgb(35, 37, 45), Color.rgb(112, 119, 139)),
        "emerald" to Palette(Color.rgb(5,  20, 15), Color.rgb(220, 255, 235), Color.rgb(15, 65, 42), Color.rgb(54, 220, 139)),
        "sunset" to Palette(Color.rgb(45, 20, 10), Color.rgb(255, 235, 220), Color.rgb(91, 42, 20), Color.rgb(255, 130, 65)),
        "crystal" to Palette(Color.rgb(8, 30, 38), Color.rgb(220, 250, 255), Color.rgb(18, 67, 78), Color.rgb(70, 220, 235)),
        "rose" to Palette(Color.rgb(38, 17, 27), Color.rgb(255, 230, 240), Color.rgb(83, 37, 57), Color.rgb(224, 135, 170))
    )

    private val fontStyles = listOf(
        "normal" to "Normal",
        "bold" to "Bold",
        "italic" to "Italic",
        "bold_italic" to "Bold Italic",
        "script" to "Script",
        "bold_script" to "Bold Script",
        "fraktur" to "Fraktur",
        "bold_fraktur" to "Bold Fraktur",
        "double" to "Double-struck",
        "sans" to "Sans-serif",
        "sans_bold" to "Sans Bold",
        "sans_italic" to "Sans Italic",
        "sans_bold_italic" to "Sans Bold Italic",
        "mono" to "Monospace",
        "circled" to "Circled",
        "negative" to "Negative Circled",
        "parenthesized" to "Parenthesized",
        "squared" to "Squared",
        "fullwidth" to "Fullwidth",
        "smallcaps" to "Small Caps",
        "superscript" to "Superscript",
        "subscript" to "Subscript",
        "underline" to "Underline",
        "double_underline" to "Double Underline",
        "strike" to "Strikethrough",
        "bold_underline" to "Bold Underline",
        "italic_underline" to "Italic Underline",
        "script_underline" to "Script Underline",
        "fraktur_underline" to "Fraktur Underline",
        "double_doubleline" to "Double-struck Double Line",
        "sans_underline" to "Sans Underline",
        "mono_underline" to "Mono Underline",
        "bold_strike" to "Bold Strike",
        "italic_strike" to "Italic Strike",
        "script_strike" to "Script Strike",
        "fraktur_strike" to "Fraktur Strike",
        "sans_strike" to "Sans Strike",
        "mono_strike" to "Mono Strike",
        "bold_doubleline" to "Bold Double Line",
        "italic_doubleline" to "Italic Double Line",
        "script_doubleline" to "Script Double Line",
        "fraktur_doubleline" to "Fraktur Double Line",
        "sans_doubleline" to "Sans Double Line",
        "mono_doubleline" to "Mono Double Line",
        "bold_fullwidth" to "Bold Fullwidth",
        "italic_fullwidth" to "Italic Fullwidth",
        "bold_smallcaps" to "Bold Small Caps",
        "italic_smallcaps" to "Italic Small Caps",
        "bold_circled" to "Bold Circled",
        "bold_parenthesized" to "Bold Parenthesized"
    )

    override fun onCreateInputView(): View {
        fontStyle = prefs.getString("font_style", "normal") ?: "normal"
        return buildKeyboard()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        shift = true
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val caps = currentInputConnection?.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES) ?: 0
        shift = prefs.getBoolean("auto_caps", true) && caps != 0
    }

    private fun buildKeyboard(): View {
        val p = themes[prefs.getString("theme", "gold")] ?: themes.getValue("gold")
        val compact = prefs.getString("mode", "high") == "low"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(p.background, darken(p.background)))
        }
        val toolbar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val tools = listOf(Triple("Aa", "Fonts", 0), Triple("☻", "Emoji", 1), Triple("▤", "Paste", 2), Triple("⚙", "Settings", 3))
        tools.forEach { (glyph, caption, index) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = rounded(p.key, p.accent, 13); isClickable = true; isFocusable = true
                addView(TextView(this@EmnolyxImeService).apply { text = glyph; textSize = 19f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD; setTextColor(p.foreground) })
                addView(TextView(this@EmnolyxImeService).apply { text = caption; textSize = 8f; gravity = Gravity.CENTER; setTextColor(p.foreground) })
                setOnClickListener {
                    when (index) {
                        0 -> { panel = if (panel == "fonts") "keys" else "fonts"; refresh() }
                        1 -> { panel = if (panel == "emoji") "keys" else "emoji"; refresh() }
                        2 -> pasteClipboard()
                        3 -> startActivity(Intent(this@EmnolyxImeService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
            toolbar.addView(item, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(5)) })
        }
        root.addView(toolbar)
        when (panel) {
            "fonts" -> buildFontPanel(root, p)
            "emoji" -> buildEmojiPanel(root, p)
            else -> buildKeys(root, p, compact)
        }
        return root
    }

    private fun buildKeys(root: LinearLayout, p: Palette, compact: Boolean) {
        val rows = if (symbols) listOf(
            listOf("1","2","3","4","5","6","7","8","9","0"),
            listOf("@","#","$","%","&","-","+","(",")","/"),
            listOf("=","*","\"","'",":",";","!","?","⌫"),
            listOf("ABC",",","space",".","↵")
        ) else listOf(
            "qwertyuiop".map { it.toString() },
            "asdfghjkl".map { it.toString() },
            listOf("⇧") + "zxcvbnm".map { it.toString() } + "⌫",
            listOf("?123",",","space",".","↵")
        )
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.forEach { key ->
                val special = key in listOf("?123","ABC","⇧","⌫","↵", "space")
                val label = if (key == "space") "English" else key
                val button = Button(this).apply {
                    text = when {
                        key.length == 1 && key[0].isLetter() && shift -> key.uppercase()
                        else -> label
                    }
                    textSize = when (key) { "space" -> 11f; else -> if (compact) 14f else 16f }
                    isAllCaps = false; typeface = Typeface.DEFAULT_BOLD
                    setTextColor(p.foreground)
                    background = rounded(if (special) darken(p.key) else p.key, p.accent, if (compact) 9 else 12)
                    setPadding(0, 0, 0, 0); stateListAnimator = null
                    setOnClickListener { handleKey(key) }
                }
                val weight = when (key) {
                    "space" -> 3.5f
                    "?123", "ABC", "⇧", "⌫", "↵" -> 1.35f
                    else -> 1f
                }
                line.addView(button, LinearLayout.LayoutParams(0, dp(if (compact) 42 else 49), weight).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) })
            }
            root.addView(line)
        }
    }

    private fun buildFontPanel(root: LinearLayout, p: Palette) {
        val heading = TextView(this).apply {
            text = "50 TEXT STYLES  •  applies to new typing"; textSize = 11f
            setTextColor(p.foreground); gravity = Gravity.CENTER; setPadding(0, dp(5), 0, dp(6))
        }
        root.addView(heading)
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fontStyles.chunked(2).forEach { pair ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (id, name) ->
                val selected = fontStyle == id
                val sample = styleText("Hello", id)
                val b = makeButton((if (selected) "✓ " else "") + name + "\n" + sample, p) {
                    fontStyle = id
                    prefs.edit().putString("font_style", id).apply()
                    panel = "keys"; refresh()
                }
                b.textSize = 12f
                line.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(2)) })
            }
            if (pair.size == 1) line.addView(View(this), LinearLayout.LayoutParams(0, dp(48), 1f))
            content.addView(line)
        }
        content.addView(makeButton("Use Normal Text", p) { fontStyle = "normal"; prefs.edit().putString("font_style", "normal").apply(); panel = "keys"; refresh() })
        content.addView(makeButton("Back to keyboard", p) { panel = "keys"; refresh() })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(220)))
        val note = TextView(this).apply {
            text = "Unicode styles may not support every accented letter. Unsupported characters stay normal."
            textSize = 10f; setTextColor(p.foreground); gravity = Gravity.CENTER; setPadding(dp(3), dp(3), dp(3), dp(2))
        }
        root.addView(note)
    }

    private fun buildEmojiPanel(root: LinearLayout, p: Palette) {
        val heading = TextView(this).apply {
            text = "EMOJI  •  kanda emoji uyishyire mu butumwa"; textSize = 11f
            setTextColor(p.foreground); gravity = Gravity.CENTER; setPadding(0, dp(5), 0, dp(7))
        }
        root.addView(heading)
        val groups = listOf(
            "😀 😃 😄 😁 😆 😅 😂 🙂 😉 😊 🥰 😍 😘 😗 😙 😚",
            "😋 😛 😜 🤪 🤗 🥳 😎 🤩 🥺 😭 😢 😡 🤔 🙄 😴 🤤",
            "❤️ 🧡 💛 💚 💙 💜 🤎 🖤 🤍 💕 💞 💓 💗 💖 💘 💝",
            "🌹 🌷 🌸 🌺 🌻 🌼 💐 ✨ ⭐ 🌙 ☀️ 🌈 🔥 🎉 🎁 🎂",
            "👍 👎 👏 🙌 🤝 🙏 💪 👌 ✌️ 🤞 🫶 👋 🤗 💃 🕺 🙋",
            "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐸 🐵 🐔 🐧",
            "🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍒 🍑 🥭 🍍 🥑 🍕 🍔",
            "⚽ 🏀 🏈 ⚾ 🎾 🏐 🎮 🎧 📱 💻 🚗 ✈️ 🚀 🏆 💎 ☕"
        )
        val labels = listOf("FACES & FEELINGS", "MORE FACES", "HEARTS", "NATURE & LOVE", "PEOPLE & HANDS", "ANIMALS", "FOOD", "ACTIVITIES & OBJECTS")
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = true; overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2),0,dp(2),dp(2)) }
        groups.forEachIndexed { groupIndex, group ->
            content.addView(TextView(this).apply {
                text = labels[groupIndex]; textSize = 9f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(p.accent); setPadding(dp(5),dp(7),dp(5),dp(3)); letterSpacing = .08f
            })
            group.split(" ").chunked(8).forEach { emojis ->
                val line = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
                emojis.forEach { emoji ->
                    val cell = TextView(this).apply {
                        text = emoji; textSize = 25f; gravity = Gravity.CENTER
                        setTextColor(Color.WHITE); includeFontPadding = true
                        isClickable = true; isFocusable = true
                        setOnClickListener { currentInputConnection?.commitText(emoji, 1); if (prefs.getBoolean("haptics", true)) vibrate() }
                    }
                    line.addView(cell, LinearLayout.LayoutParams(0, dp(42), 1f).apply { setMargins(dp(1),dp(1),dp(1),dp(1)) })
                }
                while (line.childCount < 8) line.addView(View(this), LinearLayout.LayoutParams(0, dp(42), 1f))
                content.addView(line)
            }
        }
        val back = TextView(this).apply {
            text = "⌨   Back to keyboard"; textSize = 12f; gravity = Gravity.CENTER
            setTextColor(p.foreground); background = rounded(p.key,p.accent,12); setPadding(dp(8),dp(9),dp(8),dp(9))
            setOnClickListener { panel = "keys"; refresh() }
        }
        content.addView(back, LinearLayout.LayoutParams(-1,dp(42)).apply { topMargin = dp(5) })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, dp(220)))
    }

    private fun makeButton(label: String, p: Palette, action: () -> Unit): Button = Button(this).apply {
        text = label; textSize = 13f; isAllCaps = false; setTextColor(p.foreground)
        background = rounded(p.key, p.accent, 10); setPadding(dp(2), 0, dp(2), 0)
        stateListAnimator = null; setOnClickListener { action() }
    }

    private fun handleKey(key: String) {
        val ic: InputConnection = currentInputConnection ?: return
        when (key) {
            "⌫" -> {
                val count = if (fontStyle in listOf("underline", "double_underline", "strike")) 2 else 1
                if (Build.VERSION.SDK_INT >= 24) ic.deleteSurroundingTextInCodePoints(count, 0)
                else ic.deleteSurroundingText(count, 0)
            }
            "↵" -> {
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
                if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) ic.performEditorAction(action)
                else ic.commitText("\n", 1)
            }
            "space" -> ic.commitText(" ", 1)
            "⇧" -> { shift = !shift; refresh() }
            "?123", "ABC" -> { symbols = !symbols; refresh() }
            "," -> ic.commitText(",", 1)
            "." -> {
                ic.commitText(".", 1)
                if (prefs.getBoolean("auto_caps", true)) { shift = true; refresh() }
            }
            else -> {
                var value = if (key.length == 1 && key[0].isLetter() && shift) key.uppercase() else key
                if (value.length == 1 && value[0].isLetter()) value = styleText(value, fontStyle)
                ic.commitText(value, 1)
                if (shift) { shift = false; refresh() }
            }
        }
        if (prefs.getBoolean("haptics", true)) vibrate()
    }

    private fun styleText(input: String, style: String): String {
        val decoratedBase = style.substringBefore("_underline").substringBefore("_strike").substringBefore("_doubleline").substringBefore("_fullwidth").substringBefore("_smallcaps").substringBefore("_circled").substringBefore("_parenthesized")
        val bases = mapOf(
            "bold" to (0x1D400 to 0x1D41A), "italic" to (0x1D434 to 0x1D44E),
            "bold_italic" to (0x1D468 to 0x1D482), "script" to (0x1D49C to 0x1D4B6),
            "bold_script" to (0x1D4D0 to 0x1D4EA), "fraktur" to (0x1D504 to 0x1D51E),
            "bold_fraktur" to (0x1D56C to 0x1D586), "double" to (0x1D538 to 0x1D552),
            "sans" to (0x1D5A0 to 0x1D5BA), "sans_bold" to (0x1D5D4 to 0x1D5EE),
            "sans_italic" to (0x1D608 to 0x1D622), "sans_bold_italic" to (0x1D63C to 0x1D656),
            "mono" to (0x1D670 to 0x1D68A)
        )
        val pair = bases[style] ?: bases[decoratedBase]
        val output = StringBuilder()
        var offset = 0
        while (offset < input.length) {
            val cp = input.codePointAt(offset)
            offset += Character.charCount(cp)
            val upper = Character.toUpperCase(cp)
            val lower = Character.toLowerCase(cp)
            val mapped = when {
                style == "normal" -> cp
                (style == "fullwidth" || style.endsWith("_fullwidth")) && upper in 65..90 -> 0xFF21 + upper - 65
                (style == "fullwidth" || style.endsWith("_fullwidth")) && lower in 97..122 -> 0xFF41 + lower - 97
                (style == "circled" || style.endsWith("_circled")) && upper in 65..90 -> 0x24B6 + upper - 65
                (style == "circled" || style.endsWith("_circled")) && lower in 97..122 -> 0x24D0 + lower - 97
                style == "negative" && upper in 65..90 -> 0x1F150 + upper - 65
                (style == "parenthesized" || style.endsWith("_parenthesized")) && lower in 97..122 -> 0x249C + lower - 97
                style == "squared" && upper in 65..90 -> 0x1F130 + upper - 65
                (style == "smallcaps" || style.endsWith("_smallcaps")) && lower in 97..122 -> smallCaps(lower)
                style == "superscript" -> superscript(cp)
                style == "subscript" -> subscript(cp)
                pair != null && lower in 97..122 -> pair.second + lower - 97
                pair != null && upper in 65..90 -> pair.first + upper - 65
                else -> cp
            }
            val safeMapped = if (mapped != cp && Character.getType(mapped) == Character.UNASSIGNED.toInt()) cp else mapped
            output.appendCodePoint(safeMapped)
            if (Character.isLetterOrDigit(cp)) {
                when (style) {
                    "underline", "double_underline" -> output.append('\u0332')
                    "strike" -> output.append('\u0336')
                    else -> when {
                        style.endsWith("_underline") -> output.append('\u0332')
                        style.endsWith("_doubleline") -> output.append('\u0333')
                        style.endsWith("_strike") -> output.append('\u0336')
                    }
                }
            }
        }
        return output.toString()
    }

    private fun smallCaps(cp: Int): Int {
        val chars = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ"
        val index = cp - 97
        return if (index in chars.indices) chars[index].code else cp
    }
    private fun superscript(cp: Int): Int {
        val from = "0123456789+-=()"
        val to = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾"
        val i = from.indexOf(cp.toChar())
        return if (i >= 0) to[i].code else cp
    }
    private fun subscript(cp: Int): Int {
        val from = "0123456789+-=()"
        val to = "₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎"
        val i = from.indexOf(cp.toChar())
        return if (i >= 0) to[i].code else cp
    }

    private fun pasteClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip: ClipData? = clipboard.primaryClip
        if (clip != null && clip.itemCount > 0) currentInputConnection?.commitText(clip.getItemAt(0).coerceToText(this), 1)
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        try {
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(12, 35)) else vibrator.vibrate(12)
        } catch (_: Exception) { }
    }

    private fun refresh() { setInputView(buildKeyboard()) }
    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun darken(color: Int): Int = Color.rgb((Color.red(color) * .72).toInt(), (Color.green(color) * .72).toInt(), (Color.blue(color) * .72).toInt())
}
