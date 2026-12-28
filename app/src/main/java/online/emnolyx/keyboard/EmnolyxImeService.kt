package online.emnolyx.keyboard

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputConnection
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class EmnolyxImeService : InputMethodService() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private var shift = false
    private var symbols = false
    private var panel = "keys"
    private var fontStyle = "normal"

    private data class Palette(val background: Int, val foreground: Int, val key: Int, val accent: Int)
    private val themes = mapOf(
        "purple" to Palette(Color.rgb(19, 9, 37), Color.WHITE, Color.rgb(47, 24, 77), Color.rgb(192, 112, 255)),
        "blue" to Palette(Color.rgb(5, 17, 36), Color.WHITE, Color.rgb(15, 48, 82), Color.rgb(64, 190, 255)),
        "love" to Palette(Color.rgb(40, 10, 28), Color.WHITE, Color.rgb(93, 24, 52), Color.rgb(255, 117, 174)),
        "light" to Palette(Color.rgb(235, 239, 247), Color.rgb(26, 31, 45), Color.WHITE, Color.rgb(177, 186, 205)),
        "black" to Palette(Color.rgb(8, 9, 13), Color.WHITE, Color.rgb(35, 37, 45), Color.rgb(112, 119, 139))
    )

    override fun onCreateInputView(): View = buildKeyboard()

    private fun buildKeyboard(): View {
        val theme = prefs.getString("theme", "gold") ?: "gold"
        val p = themes[theme] ?: Palette(Color.rgb(24, 19, 12), Color.rgb(255, 222, 145), Color.rgb(55, 39, 17), Color.rgb(211, 157, 50))
        val compact = prefs.getString("mode", "high") == "low"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(p.background, darken(p.background)))
        }
        val toolbar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        listOf("Aa", "☺", "▣", "⚙").forEachIndexed { index, label ->
            val item = TextView(this).apply {
                text = label; textSize = 19f; gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(p.foreground)
                background = rounded(p.key, p.accent, 13)
                setOnClickListener {
                    when (index) {
                        0 -> { panel = if (panel == "fonts") "keys" else "fonts"; refresh() }
                        1 -> { panel = if (panel == "emoji") "keys" else "emoji"; refresh() }
                        2 -> pasteClipboard()
                        3 -> {
                            val i = Intent(this@EmnolyxImeService, MainActivity::class.java)
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(i)
                        }
                    }
                }
            }
            toolbar.addView(item, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(5)) })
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
            listOf("ABC",",","English",".","↵")
        ) else listOf(
            "qwertyuiop".map { it.toString() },
            "asdfghjkl".map { it.toString() },
            listOf("⇧") + "zxcvbnm".map { it.toString() } + "⌫",
            listOf("?123",",","English",".","↵")
        )
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            row.forEach { key ->
                val special = key in listOf("?123","ABC","⇧","⌫","↵","English")
                val button = Button(this).apply {
                    text = when {
                        key.length == 1 && key[0].isLetter() && shift -> key.uppercase()
                        else -> key
                    }
                    textSize = if (compact) 14f else 16f
                    isAllCaps = false
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(p.foreground)
                    background = rounded(if (special) darken(p.key) else p.key, p.accent, if (compact) 9 else 12)
                    setPadding(0, 0, 0, 0)
                    stateListAnimator = null
                    setOnClickListener { handleKey(key) }
                }
                val weight = when (key) {
                    "English" -> 2.0f
                    "?123", "ABC", "⇧", "⌫", "↵" -> 1.35f
                    else -> 1f
                }
                line.addView(button, LinearLayout.LayoutParams(0, dp(if (compact) 42 else 49), weight).apply {
                    setMargins(dp(2), dp(3), dp(2), dp(3))
                })
            }
            root.addView(line)
        }
    }

    private fun buildFontPanel(root: LinearLayout, p: Palette) {
        val heading = TextView(this).apply {
            text = "CHOOSE TEXT STYLE  •  applies to new typing"
            textSize = 11f; setTextColor(p.foreground); gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(9))
        }
        root.addView(heading)
        val styles = listOf(
            "normal" to "Normal  •  Hello",
            "bold" to "Bold  •  𝐇𝐞𝐥𝐥𝐨",
            "italic" to "Italic  •  𝐻𝑒𝑙𝑙𝑜",
            "script" to "Script  •  ℋℯ𝓁𝓁ℴ",
            "double" to "Double  •  ℍ𝕖𝕝𝕝𝕠",
            "mono" to "Mono  •  𝙷𝚎𝚕𝚕𝚘"
        )
        styles.chunked(2).forEach { pair ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (id, label) ->
                val b = makeButton(label, p) {
                    fontStyle = id
                    prefs.edit().putString("font_style", id).apply()
                    panel = "keys"
                    refresh()
                }
                line.addView(b, LinearLayout.LayoutParams(0, dp(43), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            root.addView(line)
        }
        root.addView(makeButton("Back to keyboard", p) { panel = "keys"; refresh() }, LinearLayout.LayoutParams(-1, dp(40)))
        val note = TextView(this).apply {
            text = "Some languages and special characters may remain in normal text because Unicode has no matching styled letters."
            textSize = 10f; setTextColor(p.foreground); gravity = Gravity.CENTER
        }
        root.addView(note)
    }

    private fun buildEmojiPanel(root: LinearLayout, p: Palette) {
        val heading = TextView(this).apply {
            text = "EMOJI  •  tap to insert"
            textSize = 12f; setTextColor(p.foreground); gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(8))
        }
        root.addView(heading)
        listOf(
            "😀 😃 😄 😁 😆 😅 😂 🙂 😉 😊 🥰 😍",
            "😘 😗 😙 😚 😋 😛 😜 🤪 🤗 🥳 😎 🤩",
            "❤️ 🧡 💛 💚 💙 💜 🤎 🖤 🤍 💕 💞 💓",
            "🌹 🌷 🌸 🌺 🌻 🌼 💐 ✨ ⭐ 🌙 ☀️",
            "👍 👏 🙌 🤝 🙏 💪 👌 ✌️ 🤞 🫶"
        ).forEach { group ->
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            group.split(" ").forEach { emoji ->
                line.addView(makeButton(emoji, p) { currentInputConnection?.commitText(emoji, 1) },
                    LinearLayout.LayoutParams(0, dp(39), 1f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
            }
            root.addView(line)
        }
        root.addView(makeButton("Back to keyboard", p) { panel = "keys"; refresh() }, LinearLayout.LayoutParams(-1, dp(39)))
    }

    private fun makeButton(label: String, p: Palette, action: () -> Unit): Button =
        Button(this).apply {
            text = label; textSize = 13f; isAllCaps = false
            setTextColor(p.foreground); background = rounded(p.key, p.accent, 10)
            setPadding(dp(2), 0, dp(2), 0); stateListAnimator = null
            setOnClickListener { action() }
        }

    private fun handleKey(key: String) {
        val ic: InputConnection = currentInputConnection ?: return
        when (key) {
            "⌫" -> ic.deleteSurroundingText(1, 0)
            "↵" -> ic.commitText("\n", 1)
            "⇧" -> { shift = !shift; refresh() }
            "?123", "ABC" -> { symbols = !symbols; refresh() }
            "English" -> { /* Language switching is not enabled until additional layouts are installed. */ }
            "," -> ic.commitText(",", 1)
            "." -> ic.commitText(".", 1)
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
        val bases = mapOf(
            "bold" to Pair(0x1D5D4, 0x1D5EE),
            "italic" to Pair(0x1D608, 0x1D622),
            "script" to Pair(0x1D4D0, 0x1D4EA),
            "double" to Pair(0x1D538, 0x1D552),
            "mono" to Pair(0x1D670, 0x1D68A)
        )
        val pair = bases[style] ?: return input
        return input.map { ch ->
            val cp = ch.code
            val lower = Character.toLowerCase(cp)
            val upper = Character.toUpperCase(cp)
            val mapped = when {
                lower in 97..122 -> pair.second + lower - 97
                upper in 65..90 -> pair.first + upper - 65
                else -> cp
            }
            String(Character.toChars(mapped))
        }.joinToString("")
    }

    private fun pasteClipboard() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clip: ClipData? = clipboard.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0).coerceToText(this)
            currentInputConnection?.commitText(text, 1)
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        try {
            val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(12, 35))
            else vibrator.vibrate(12)
        } catch (_: Exception) {}
    }

    private fun refresh() { setInputView(buildKeyboard()) }
    private fun rounded(color: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun darken(color: Int): Int {
        val r = (Color.red(color) * .72).toInt()
        val g = (Color.green(color) * .72).toInt()
        val b = (Color.blue(color) * .72).toInt()
        return Color.rgb(r, g, b)
    }
}
