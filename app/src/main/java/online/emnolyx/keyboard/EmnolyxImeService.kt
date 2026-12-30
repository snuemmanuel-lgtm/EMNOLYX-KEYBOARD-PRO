package online.emnolyx.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.text.InputType
import android.text.TextUtils
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.LinearLayout
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray

class EmnolyxImeService : InputMethodService() {
    private val prefs by lazy { getSharedPreferences("keyboard_prefs", Context.MODE_PRIVATE) }
    private var shift = false
    private var symbols = false
    private var symbolPage = 0
    private var panel = "keys"
    private var emojiCategory = 0
    private var fontStyle = "normal"
    private val selectedClips = mutableSetOf<String>()
    private var clipboardSelectionMode = false
    private var clipboardPreviewValue: String? = null
    private var clipboardManager: ClipboardManager? = null
    private var clipboardPreview: String? = null
    private val clipboardListener =
        ClipboardManager.OnPrimaryClipChangedListener {
            savePrimaryClipIfAllowed()
        }
    private var speechRecognizer: SpeechRecognizer? = null
    private var keyTextToSpeech: TextToSpeech? = null
    private var speechLanguageTag: String? = null
    private var keySoundPool: SoundPool? = null
    private var keyClickSoundId = 0
    private var keyClickSoundLoaded = false
    private val deleteHandler = Handler(Looper.getMainLooper())
    private var isDeleting = false
    private val deleteRunnable = object : Runnable {
        override fun run() {
            if (!isDeleting) return
            deleteOneCharacter()
            deleteHandler.postDelayed(this, 15)
        }
    }

    private data class Palette(
        val background: Int,
        val foreground: Int,
        val key: Int,
        val accent: Int,
        val special: Int,
        val number: Int
    )

    private val themes = mapOf(
        "gold" to Palette(Color.rgb(0, 0, 0), Color.rgb(15, 15, 15), Color.rgb(247, 231, 65), Color.rgb(255, 194, 0), Color.WHITE, Color.rgb(244, 166, 0)),
        "purple" to Palette(Color.rgb(8, 5, 15), Color.WHITE, Color.rgb(125, 63, 190), Color.rgb(190, 126, 255), Color.rgb(242, 232, 255), Color.rgb(83, 37, 136)),
        "blue" to Palette(Color.rgb(4, 10, 20), Color.WHITE, Color.rgb(28, 104, 174), Color.rgb(82, 184, 255), Color.rgb(232, 245, 255), Color.rgb(18, 67, 120)),
        "love" to Palette(Color.rgb(20, 4, 13), Color.WHITE, Color.rgb(205, 70, 124), Color.rgb(255, 143, 187), Color.rgb(255, 237, 245), Color.rgb(136, 33, 79)),
        "light" to Palette(Color.rgb(28, 30, 34), Color.rgb(24, 27, 30), Color.rgb(244, 246, 249), Color.rgb(170, 183, 202), Color.WHITE, Color.rgb(218, 224, 232)),
        "black" to Palette(Color.rgb(0, 0, 0), Color.WHITE, Color.rgb(52, 55, 62), Color.rgb(129, 137, 151), Color.rgb(238, 240, 244), Color.rgb(35, 38, 44)),
        "emerald" to Palette(Color.rgb(2, 15, 8), Color.rgb(4, 25, 13), Color.rgb(48, 211, 112), Color.rgb(115, 255, 172), Color.WHITE, Color.rgb(18, 137, 69)),
        "sunset" to Palette(Color.rgb(22, 8, 2), Color.WHITE, Color.rgb(232, 104, 43), Color.rgb(255, 177, 92), Color.rgb(255, 243, 232), Color.rgb(157, 58, 19)),
        "crystal" to Palette(Color.rgb(2, 15, 20), Color.rgb(4, 22, 26), Color.rgb(74, 215, 224), Color.rgb(139, 248, 255), Color.WHITE, Color.rgb(20, 126, 142)),
        "rose" to Palette(Color.rgb(19, 7, 13), Color.rgb(28, 13, 20), Color.rgb(226, 153, 181), Color.rgb(255, 204, 220), Color.WHITE, Color.rgb(167, 82, 116)),
        "love_falling" to Palette(Color.rgb(24, 3, 12), Color.WHITE, Color.rgb(220, 48, 100), Color.rgb(255, 105, 145), Color.rgb(255, 235, 243), Color.rgb(125, 20, 58)),
        "love_rising" to Palette(Color.rgb(30, 4, 18), Color.WHITE, Color.rgb(245, 75, 135), Color.rgb(255, 150, 190), Color.WHITE, Color.rgb(150, 30, 80)),
        "love_purple" to Palette(Color.rgb(15, 5, 30), Color.WHITE, Color.rgb(125, 65, 190), Color.rgb(205, 145, 255), Color.WHITE, Color.rgb(75, 30, 125)),
        "love_rose" to Palette(Color.rgb(30, 8, 18), Color.WHITE, Color.rgb(225, 105, 150), Color.rgb(255, 180, 205), Color.WHITE, Color.rgb(145, 45, 90)),
        "love_gold" to Palette(Color.rgb(25, 15, 3), Color.WHITE, Color.rgb(205, 145, 35), Color.rgb(255, 210, 95), Color.WHITE, Color.rgb(125, 80, 15)),
        "ocean" to Palette(Color.rgb(3, 17, 35), Color.WHITE, Color.rgb(20, 145, 170), Color.rgb(65, 220, 235), Color.WHITE, Color.rgb(15, 75, 125)),
        "fire" to Palette(Color.rgb(30, 7, 4), Color.WHITE, Color.rgb(220, 55, 25), Color.rgb(255, 155, 35), Color.WHITE, Color.rgb(145, 35, 12)),
        "galaxy" to Palette(Color.rgb(13, 5, 35), Color.WHITE, Color.rgb(105, 55, 190), Color.rgb(70, 145, 255), Color.WHITE, Color.rgb(55, 30, 115)),
        "tropical" to Palette(Color.rgb(4, 25, 13), Color.WHITE, Color.rgb(35, 155, 75), Color.rgb(235, 215, 55), Color.WHITE, Color.rgb(20, 95, 45)),
        "bliss" to Palette(Color.rgb(30, 7, 17), Color.WHITE, Color.rgb(225, 75, 115), Color.rgb(255, 155, 75), Color.WHITE, Color.rgb(145, 40, 65)),
        "arctic" to Palette(Color.rgb(5, 20, 32), Color.WHITE, Color.rgb(90, 195, 220), Color.rgb(205, 235, 245), Color.WHITE, Color.rgb(45, 100, 135)),
        "rainbow" to Palette(Color.rgb(18, 8, 28), Color.WHITE, Color.rgb(205, 65, 155), Color.rgb(85, 190, 245), Color.WHITE, Color.rgb(105, 55, 175)),
        "hearts_red" to Palette(Color.rgb(30, 4, 12), Color.WHITE, Color.rgb(205, 35, 65), Color.rgb(255, 115, 135), Color.WHITE, Color.rgb(125, 15, 40)),
        "hearts_green" to Palette(Color.rgb(4, 24, 12), Color.WHITE, Color.rgb(35, 145, 75), Color.rgb(125, 230, 155), Color.WHITE, Color.rgb(15, 85, 40)),
        "hearts_pink" to Palette(Color.rgb(24, 5, 28), Color.WHITE, Color.rgb(190, 65, 165), Color.rgb(245, 145, 220), Color.WHITE, Color.rgb(105, 30, 115))
    )

    private val fontStyles = listOf(
        "normal" to "Normal", "bold" to "Bold", "italic" to "Italic", "bold_italic" to "Bold Italic",
        "script" to "Script", "bold_script" to "Bold Script", "fraktur" to "Fraktur", "bold_fraktur" to "Bold Fraktur",
        "double" to "Double-struck", "sans" to "Sans-serif", "sans_bold" to "Sans Bold", "sans_italic" to "Sans Italic",
        "sans_bold_italic" to "Sans Bold Italic", "mono" to "Monospace", "circled" to "Circled", "negative" to "Negative Circled",
        "parenthesized" to "Parenthesized", "squared" to "Squared", "fullwidth" to "Fullwidth", "smallcaps" to "Small Caps",
        "superscript" to "Superscript", "subscript" to "Subscript", "underline" to "Underline", "double_underline" to "Double Underline",
        "strike" to "Strikethrough", "bold_underline" to "Bold Underline", "italic_underline" to "Italic Underline",
        "script_underline" to "Script Underline", "fraktur_underline" to "Fraktur Underline", "double_doubleline" to "Double-struck Double Line",
        "sans_underline" to "Sans Underline", "mono_underline" to "Mono Underline", "bold_strike" to "Bold Strike",
        "italic_strike" to "Italic Strike", "script_strike" to "Script Strike", "fraktur_strike" to "Fraktur Strike",
        "sans_strike" to "Sans Strike", "mono_strike" to "Mono Strike", "bold_doubleline" to "Bold Double Line",
        "italic_doubleline" to "Italic Double Line", "script_doubleline" to "Script Double Line", "fraktur_doubleline" to "Fraktur Double Line",
        "sans_doubleline" to "Sans Double Line", "mono_doubleline" to "Mono Double Line", "bold_fullwidth" to "Bold Fullwidth",
        "italic_fullwidth" to "Italic Fullwidth", "bold_smallcaps" to "Bold Small Caps", "italic_smallcaps" to "Italic Small Caps",
        "bold_circled" to "Bold Circled", "bold_parenthesized" to "Bold Parenthesized"
    )

    override fun onCreate() {
        super.onCreate()

        val soundAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        keySoundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(soundAttributes)
            .build()

        keySoundPool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == keyClickSoundId) {
                keyClickSoundLoaded = true
            }
        }

        keyClickSoundId = keySoundPool?.load(this, R.raw.keyboard_click, 1) ?: 0

        keyTextToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tag = prefs.getString("keyboard_language", "en-GB") ?: "en-GB"
                keyTextToSpeech?.language = Locale.forLanguageTag(tag)
                speechLanguageTag = tag
            }
        }
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
    }

    override fun onCreateInputView(): View {
        fontStyle = prefs.getString("font_style", "normal") ?: "normal"
        return buildKeyboard()
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        shift = true
        panel = "keys"
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val caps = currentInputConnection?.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES) ?: 0
        shift = prefs.getBoolean("auto_caps", true) && caps != 0
        fontStyle = prefs.getString("font_style", "normal") ?: "normal"
        refresh()
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        clipboardManager = null
        isDeleting = false
        deleteHandler.removeCallbacks(deleteRunnable)
        stopVoiceInput(false)
        keyTextToSpeech?.stop()
        keyTextToSpeech?.shutdown()
        keyTextToSpeech = null

        keySoundPool?.release()
        keySoundPool = null
        keyClickSoundId = 0
        keyClickSoundLoaded = false

        super.onDestroy()
    }

    private fun selectedLoveTheme(): String {
        val selected = prefs.getString("theme", "gold") ?: "gold"
        return selected.takeIf {
            it in setOf("love_falling", "love_rising", "love_purple", "love_rose", "love_gold")
        } ?: ""
    }

    private fun isLoveAnimationEnabled(): Boolean {
        return selectedLoveTheme().isNotEmpty() && prefs.getBoolean("love_animations", true)
    }

    private fun loadKeyboardBackground(uriString: String, targetWidth: Int, targetHeight: Int): android.graphics.Bitmap? {
        return try {
            val uri = android.net.Uri.parse(uriString)
            val bounds = android.graphics.BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, bounds)
            }

            var sample = 1
            while (
                bounds.outWidth / sample > targetWidth * 2 ||
                bounds.outHeight / sample > targetHeight * 2
            ) {
                sample *= 2
            }

            val options = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = sample.coerceAtLeast(1)
            }
            contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, options)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun buildKeyboard(): View {
        val selectedTheme = prefs.getString("theme", "gold") ?: "gold"
        val p = themes[selectedTheme] ?: themes.getValue("gold")
        val height = prefs.getInt("keyboard_height_dp", 286).coerceIn(240, 370)
        val widthPercent = prefs.getInt("keyboard_width_percent", 100).coerceIn(80, 100)
        val screenWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density).toInt()
        val sideInset = ((screenWidthDp * (100 - widthPercent)) / 200).coerceAtLeast(0)

        val heartThemes = setOf("hearts_red", "hearts_green", "hearts_pink")
        val blackBackgroundThemes = setOf("ocean", "fire", "galaxy", "tropical", "bliss", "arctic", "rainbow")
        val isHeartTheme = selectedTheme in heartThemes
        val backgroundUri = prefs.getString("keyboard_background_uri", null)
        val hasPhotoBackground = !backgroundUri.isNullOrBlank()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4) + dp(sideInset), dp(3), dp(4) + dp(sideInset), dp(4))
            setBackgroundColor(
                if (hasPhotoBackground || isHeartTheme || selectedTheme in blackBackgroundThemes) {
                    Color.BLACK
                } else {
                    p.background
                }
            )
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(height))
            minimumHeight = dp(height)
        }

        buildToolbar(root, p)

        val brandLabel = android.text.SpannableString("EMNOLYX  KEYBOARD PRO").apply {
            setSpan(
                android.text.style.ForegroundColorSpan(Color.rgb(255, 195, 0)),
                0, 7,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(
                android.text.style.ForegroundColorSpan(Color.rgb(235, 238, 245)),
                9, length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
            setSpan(
                android.text.style.StyleSpan(Typeface.BOLD_ITALIC),
                0, length,
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }

        val brand = TextView(this).apply {
            text = brandLabel
            textSize = 13f
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC)
            letterSpacing = 0.03f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setShadowLayer(dp(3).toFloat(), 0f, 0f, Color.rgb(255, 190, 0))
            setBackgroundColor(Color.TRANSPARENT)
        }
        val brandStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), 0, dp(10), 0)
        }

        val goldLine = Color.rgb(255, 195, 0)
        val leftLine = View(this).apply {
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.TRANSPARENT, goldLine)
            )
        }
        val rightLine = View(this).apply {
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(goldLine, Color.TRANSPARENT)
            )
        }

        brandStrip.addView(leftLine, LinearLayout.LayoutParams(0, dp(1), 1f))
        brandStrip.addView(
            brand,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                -1
            )
        )
        brandStrip.addView(rightLine, LinearLayout.LayoutParams(0, dp(1), 1f))
        root.addView(brandStrip, LinearLayout.LayoutParams(-1, dp(20)))

        if (isLoveAnimationEnabled() || isHeartTheme || hasPhotoBackground) {
            val stage = FrameLayout(this)
            root.addView(stage, LinearLayout.LayoutParams(-1, dp(height - 71)))

            if (hasPhotoBackground) {
                val bitmap = loadKeyboardBackground(
                    backgroundUri!!,
                    resources.displayMetrics.widthPixels,
                    dp(height - 71)
                )
                if (bitmap != null) {
                    stage.addView(
                        ImageView(this).apply {
                            setImageBitmap(bitmap)
                            scaleType = ImageView.ScaleType.CENTER_CROP
                        },
                        FrameLayout.LayoutParams(-1, -1)
                    )
                }
            } else if (isLoveAnimationEnabled()) {
                stage.addView(
                    LoveAnimationView(this, selectedLoveTheme()),
                    FrameLayout.LayoutParams(-1, -1)
                )
            } else if (isHeartTheme) {
                stage.addView(
                    HeartPatternView(this, selectedTheme),
                    FrameLayout.LayoutParams(-1, -1)
                )
            }

            if (hasPhotoBackground && isLoveAnimationEnabled()) {
                stage.addView(
                    LoveAnimationView(this, selectedLoveTheme()),
                    FrameLayout.LayoutParams(-1, -1)
                )
            }

            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.TRANSPARENT)
            }
            stage.addView(content, FrameLayout.LayoutParams(-1, -1))

            when (panel) {
                "fonts" -> buildFontPanel(content, p, height)
                "emoji" -> buildEmojiPanel(content, p, height)
                "clipboard" -> buildClipboardPanel(content, p, height)
                "more" -> buildMorePanel(content, p, height)
                else -> buildKeys(content, p, height)
            }
        } else {
            when (panel) {
                "fonts" -> buildFontPanel(root, p, height)
                "emoji" -> buildEmojiPanel(root, p, height)
                "clipboard" -> buildClipboardPanel(root, p, height)
                "more" -> buildMorePanel(root, p, height)
                else -> buildKeys(root, p, height)
            }
        }

        return root
    }

    private fun buildToolbar(root: LinearLayout, p: Palette) {
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val actions = mutableListOf(
            "emoji" to "Emoji",
            "clipboard" to "Clipboard",
            "keyboard" to "Keyboard",
            "fonts" to "Fonts",
            "voice" to "Microphone",
            "settings" to "Settings",
            "more" to "More"
        )

        if (panel == "clipboard") actions.add("delete" to "Delete")

        actions.forEach { (kind, description) ->
            val item = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                contentDescription = description
            }

            if (kind == "clipboard" && !clipboardPreview.isNullOrBlank()) {
                val previewText = TextView(this).apply {
                    text = clipboardPreview
                    textSize = 12f
                    setTextColor(p.accent)
                    gravity = Gravity.CENTER
                    setSingleLine(true)
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(3), 0, dp(2), 0)
                    setOnClickListener {
                        val value = clipboardPreviewValue
                        val ic = currentInputConnection
                        if (!value.isNullOrBlank() && ic != null) {
                            ic.commitText(value, 1)
                            clipboardPreview = null
                            clipboardPreviewValue = null
                            clipboardSelectionMode = false
                            selectedClips.clear()
                            panel = "keys"
                            refresh()
                        } else {
                            Toast.makeText(
                                this@EmnolyxImeService,
                                "No active text field.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
                item.addView(previewText, LinearLayout.LayoutParams(0, -1, 1f))

                val close = TextView(this).apply {
                    text = "×"
                    textSize = 20f
                    setTextColor(p.accent)
                    gravity = Gravity.CENTER
                    contentDescription = "Hide clipboard preview"
                    setPadding(dp(3), 0, dp(5), 0)
                    setOnClickListener {
                        clipboardPreview = null
                        clipboardPreviewValue = null
                        refresh()
                    }
                }
                item.addView(close, LinearLayout.LayoutParams(dp(25), -1))
            } else {
                item.addView(
                    ToolbarIconView(this, kind, p.accent),
                    LinearLayout.LayoutParams(dp(24), dp(24))
                )
                item.setOnClickListener {
                    when (kind) {
                        "emoji" -> togglePanel("emoji")
                        "clipboard" -> togglePanel("clipboard")
                        "keyboard" -> {
                            symbols = false
                            clipboardSelectionMode = false
                            selectedClips.clear()
                            panel = "keys"
                            refresh()
                        }
                        "fonts" -> togglePanel("fonts")
                        "voice" -> startVoiceInput()
                        "settings" -> startActivity(
                            Intent(this@EmnolyxImeService, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        "more" -> togglePanel("more")
                        "delete" -> {
                            if (!clipboardSelectionMode) {
                                clipboardSelectionMode = true
                                selectedClips.clear()
                            } else if (selectedClips.isNotEmpty()) {
                                val remaining = getSavedClips()
                                    .filterNot { it in selectedClips }
                                val array = JSONArray()
                                remaining.forEach { array.put(it) }
                                prefs.edit()
                                    .putString("saved_clips", array.toString())
                                    .apply()
                                selectedClips.clear()
                                clipboardSelectionMode = false
                                Toast.makeText(
                                    this@EmnolyxImeService,
                                    "Selected clips deleted.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                clipboardSelectionMode = false
                                selectedClips.clear()
                            }
                            refresh()
                        }
                    }
                }
            }

            toolbar.addView(
                item,
                LinearLayout.LayoutParams(
                    0, dp(43),
                    if (kind == "clipboard" && !clipboardPreview.isNullOrBlank()) 2.5f else 1f
                )
            )
        }

        root.addView(toolbar, LinearLayout.LayoutParams(-1, dp(43)))
        val divider = View(this).apply {
            setBackgroundColor(
                Color.argb(70, Color.red(p.accent), Color.green(p.accent), Color.blue(p.accent))
            )
        }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun buildKeys(root: LinearLayout, p: Palette, keyboardHeight: Int) {
        val keyFont = prefs.getInt("key_font_size_sp", 25).coerceIn(10, 30).toFloat()
        val rowsAfterNumbers = if (symbols) 3 else 4
        val rowHeight = ((keyboardHeight - 43 - 1 - 12 - 20) / (rowsAfterNumbers + 1)).coerceIn(34, 62)

        addKeyRow(root, (1..9).map { it.toString() } + "0", p, rowHeight, keyFont - 1f, "number")

        if (symbols) {
            if (symbolPage == 0) {
                addKeyRow(root, listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"), p, rowHeight, keyFont, "normal")
                addKeyRow(root, listOf("=", "*", "\"", "'", ":", ";", "!", "?", "⌫"), p, rowHeight, keyFont, "symbols")
                addKeyRow(root, listOf("ABC", "2/2", ",", "space", ".", "↵"), p, rowHeight, keyFont, "bottom")
            } else {
                addKeyRow(root, listOf("[", "]", "{", "}", "<", ">", "^", "_", "\\", "|"), p, rowHeight, keyFont, "normal")
                addKeyRow(root, listOf("~", "`", "€", "£", "¥", "•", "°", "…", "⌫"), p, rowHeight, keyFont, "symbols")
                addKeyRow(root, listOf("ABC", "1/2", ",", "space", ".", "↵"), p, rowHeight, keyFont, "bottom")
            }
        } else {
            addKeyRow(root, "qwertyuiop".map { it.toString() }, p, rowHeight, keyFont, "normal")
            addKeyRow(root, "asdfghjkl".map { it.toString() }, p, rowHeight, keyFont, "middle")
            addKeyRow(root, listOf("⇧") + "zxcvbnm".map { it.toString() } + "⌫", p, rowHeight, keyFont, "letters")
            addKeyRow(root, listOf("?123", ",", "space", ".", "↵"), p, rowHeight, keyFont, "bottom")
        }
    }

    private fun addKeyRow(parent: LinearLayout, keys: List<String>, p: Palette, height: Int, fontSize: Float, rowType: String) {
        val line = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val currentTheme = prefs.getString("theme", "gold") ?: "gold"
            val hasPhotoBackground = !prefs.getString("keyboard_background_uri", null).isNullOrBlank()
            val transparentRows = isLoveAnimationEnabled() ||
                currentTheme in setOf("hearts_red", "hearts_green", "hearts_pink") ||
                hasPhotoBackground
            setBackgroundColor(if (transparentRows) Color.TRANSPARENT else Color.BLACK)
            if (rowType == "middle") {
                setPadding(dp(18), 0, dp(18), 0)
            }
        }
        keys.forEach { key ->
            val isBottomAction = key in listOf("?123", "ABC", "⇧", "⌫", "↵", ",", ".")
            val isNumber = rowType == "number"
            val isSpecial = isBottomAction || key == "space"
            val label = when (key) {
                "space" -> languageLabel(prefs.getString("keyboard_language", "en-GB") ?: "en-GB")
                else -> key
            }
            val keyView = object : TextView(this) {
                override fun onDraw(canvas: android.graphics.Canvas) {
                    if (key == "⇧" || key == "↵") {
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.BLACK
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = dp(3).toFloat() / 0.6f
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        val w = width.toFloat()
                        val h = height.toFloat()
                        canvas.save()
                        canvas.scale(0.6f, 0.6f, w / 2f, h / 2f)
                        if (key == "⇧") {
                            val arrow = android.graphics.Path().apply {
                                moveTo(w * 0.5f, h * 0.20f)
                                lineTo(w * 0.23f, h * 0.48f)
                                lineTo(w * 0.39f, h * 0.48f)
                                lineTo(w * 0.39f, h * 0.78f)
                                lineTo(w * 0.61f, h * 0.78f)
                                lineTo(w * 0.61f, h * 0.48f)
                                lineTo(w * 0.77f, h * 0.48f)
                                close()
                            }
                            canvas.drawPath(arrow, paint)
                        } else {
                            val arrow = android.graphics.Path().apply {
                                moveTo(w * 0.72f, h * 0.20f)
                                lineTo(w * 0.72f, h * 0.62f)
                                quadTo(w * 0.72f, h * 0.72f, w * 0.62f, h * 0.72f)
                                lineTo(w * 0.32f, h * 0.72f)
                                moveTo(w * 0.47f, h * 0.56f)
                                lineTo(w * 0.32f, h * 0.72f)
                                lineTo(w * 0.47f, h * 0.88f)
                            }
                            canvas.drawPath(arrow, paint)
                        }
                        canvas.restore()
                    } else {
                        super.onDraw(canvas)
                    }
                }
            }.apply {
                text = when {
                    key == "⇧" || key == "↵" -> ""
                    key.length == 1 && key[0].isLetter() && shift -> key.uppercase()
                    else -> label
                }
                textSize = when (key) {
                    "space" -> (fontSize - 7f).coerceAtLeast(9f)
                    "?123", "ABC", "⌫" -> (fontSize - 4f).coerceAtLeast(10f)
                    else -> fontSize
                }
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(if (isSpecial) Color.BLACK else p.foreground)
                val color = when {
                    isNumber -> p.number
                    isSpecial -> p.special
                    else -> p.key
                }
                val selectedTheme = prefs.getString("theme", "gold") ?: "gold"
                val isHeartTheme = selectedTheme in setOf("hearts_red", "hearts_green", "hearts_pink")
                val hasPhotoBackground = !prefs.getString("keyboard_background_uri", null).isNullOrBlank()
                val keyColor = if (isHeartTheme || hasPhotoBackground) {
                    Color.argb(145, Color.red(color), Color.green(color), Color.blue(color))
                } else color
                background = if (key == "⇧" || key == "↵") {
                    rounded(Color.WHITE, Color.rgb(215, 218, 224), 5)
                } else {
                    rounded(keyColor, if (isSpecial) Color.rgb(215, 218, 224) else p.accent, 5)
                }
                setPadding(dp(1), 0, dp(1), 0)
                isClickable = true
                isFocusable = true
                stateListAnimator = null
                if (key == "⌫") {
                    setOnTouchListener { _, event ->
                        when (event.action) {
                            android.view.MotionEvent.ACTION_DOWN -> {
                                isDeleting = true
                                deleteOneCharacter()
                                deleteHandler.removeCallbacks(deleteRunnable)
                                deleteHandler.postDelayed(deleteRunnable, 250)
                                true
                            }
                            android.view.MotionEvent.ACTION_UP,
                            android.view.MotionEvent.ACTION_CANCEL -> {
                                isDeleting = false
                                deleteHandler.removeCallbacks(deleteRunnable)
                                true
                            }
                            else -> true
                        }
                    }
                } else {
                    setOnClickListener { handleKey(key) }
                }
            }
            val weight = when (key) {
                "space" -> 4.1f
                "⇧", "⌫", "↵" -> 1.55f
                "?123", "ABC" -> 1.25f
                ",", "." -> .72f
                else -> 1f
            }
            line.addView(keyView, LinearLayout.LayoutParams(0, dp(height - 6), weight).apply {
                setMargins(dp(3), dp(3), dp(3), dp(3))
            })
        }
        parent.addView(line, LinearLayout.LayoutParams(-1, dp(height)))
    }

    private fun buildFontPanel(root: LinearLayout, p: Palette, keyboardHeight: Int) {
        val heading = panelHeading("50 FONT STYLES  •  applies to new typing", p)
        root.addView(heading)
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fontStyles.chunked(2).forEach { pair ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { (id, name) ->
                val selected = fontStyle == id
                val b = makePanelButton((if (selected) "✓  " else "") + name + "   " + styleText("Emnolyx", id), p) {
                    fontStyle = id
                    prefs.edit().putString("font_style", id).apply()
                    panel = "keys"
                    refresh()
                }
                line.addView(b, LinearLayout.LayoutParams(0, dp(43), 1f).apply { setMargins(dp(3), dp(2), dp(3), dp(2)) })
            }
            if (pair.size == 1) line.addView(View(this), LinearLayout.LayoutParams(0, dp(43), 1f))
            content.addView(line)
        }
        content.addView(makePanelButton("Use normal text / Subira ku nyandiko isanzwe", p) {
            fontStyle = "normal"; prefs.edit().putString("font_style", "normal").apply(); panel = "keys"; refresh()
        })
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(panelNote("Unsupported accented letters stay unchanged. These are Unicode styles, not installed phone fonts.", p))
    }

    private fun buildEmojiPanel(root: LinearLayout, p: Palette, keyboardHeight: Int) {
        root.addView(panelHeading("EMOJI  •  hitamo icyiciro, ukande emoji", p))

        val categories = listOf(
            "😄" to listOf(
                "😀 😃 😄 😁 😆 😅 😂 🙂 🙃 😉 😊 😇 🥰 😍 😘 😗 😙 😚",
                "😋 😛 😜 🤪 🤗 🥳 😎 🤩 🥺 😭 😢 😡 🤔 🙄 😴 🤤",
                "👍 👎 👏 🙌 🤝 🙏 💪 👌 ✌️ 🤞 🫶 👋 💃 🕺 🙋"
            ),
            "❤️" to listOf(
                "❤️ 🧡 💛 💚 💙 💜 🤎 🖤 🤍 💕 💞 💓 💗 💖 💘 💝",
                "💟 ❣️ 💔 ❤️‍🔥 ❤️‍🩹 💑 💏 💋 🥰 😍 😘"
            ),
            "🌷" to listOf(
                "🌹 🌷 🌸 🌺 🌻 🌼 💐 🪷 🪻 🌱 🌿 🍀 🌳 🌴",
                "✨ ⭐ 🌟 💫 🌙 ☀️ 🌈 🔥 🌊 ☁️ ❄️ 🌧️"
            ),
            "🎁" to listOf(
                "🎁 🎂 🎉 🎊 🎈 🎀 🧸 🏆 💎 💍 🎵 🎶",
                "🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐸 🐵 🐔 🐧",
                "🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🫐 🍒 🍑 🥭 🍍 🥑 🍕 🍔"
            ),
            "💻" to listOf(
                "⚽ 🏀 🏈 ⚾ 🎾 🏐 🏓 🏸 🥇 🏅 🎮 🎧",
                "📱 💻 🖥️ ⌨️ 🖱️ 📷 📸 🚗 ✈️ 🚀 🚲 🚌",
                "☕ 🍵 📚 ✏️ 📝 📦 🔑 🔒 🏠 🌍 ❤️"
            )
        )

        if (emojiCategory !in categories.indices) emojiCategory = 0

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        categories.forEachIndexed { index, category ->
            val selected = emojiCategory == index
            val tab = TextView(this).apply {
                text = category.first
                textSize = 25f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                background = rounded(
                    if (selected) p.accent else p.key,
                    p.accent,
                    9
                )
                setOnClickListener {
                    emojiCategory = index
                    refresh()
                }
            }
            tabs.addView(
                tab,
                LinearLayout.LayoutParams(0, dp(43), 1f).apply {
                    setMargins(dp(3), dp(2), dp(3), dp(4))
                }
            )
        }
        root.addView(tabs, LinearLayout.LayoutParams(-1, dp(48)))

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }

        categories[emojiCategory].second.forEach { group ->
            group.split(" ").chunked(8).forEach { emojis ->
                val line = LinearLayout(this).apply {
                    gravity = Gravity.CENTER
                    orientation = LinearLayout.HORIZONTAL
                }
                emojis.forEach { emoji ->
                    val cell = TextView(this).apply {
                        text = emoji
                        textSize = 25f
                        gravity = Gravity.CENTER
                        includeFontPadding = true
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            currentInputConnection?.commitText(emoji, 1)
                            if (prefs.getBoolean("haptics", true)) vibrate()
                        }
                    }
                    line.addView(
                        cell,
                        LinearLayout.LayoutParams(0, dp(39), 1f).apply {
                            setMargins(dp(1), dp(1), dp(1), dp(1))
                        }
                    )
                }
                while (line.childCount < 8) {
                    line.addView(View(this), LinearLayout.LayoutParams(0, dp(39), 1f))
                }
                content.addView(line)
            }
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun getSavedClips(): MutableList<String> {
        val raw = prefs.getString("saved_clips", "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            MutableList(array.length()) { i -> array.getString(i) }
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    private fun saveClip(value: String): Boolean {
        val clean = value.trim()
        if (clean.isEmpty()) return false

        val clips = getSavedClips()
        clips.remove(clean)
        clips.add(0, clean)

        val array = JSONArray()
        clips.take(30).forEach { array.put(it) }
        prefs.edit().putString("saved_clips", array.toString()).apply()
        return true
    }

    private fun savePrimaryClipIfAllowed() {
        try {
            val clip = clipboardManager?.primaryClip ?: return
            if (clip.itemCount == 0) return

            if (Build.VERSION.SDK_INT >= 33 &&
                clip.description.extras?.getBoolean(
                    ClipDescription.EXTRA_IS_SENSITIVE, false
                ) == true
            ) return

            val value = clip.getItemAt(0).coerceToText(this)?.toString()
            if (value.isNullOrBlank()) return

            clipboardPreviewValue = value.trim()
            clipboardPreview = value.trim().split(Regex("\\s+")).firstOrNull()

            saveClip(value)

            Handler(Looper.getMainLooper()).post {
                if (isInputViewShown) refresh()
            }
        } catch (_: SecurityException) {
            // Android may restrict clipboard access.
        } catch (_: Exception) {
            // Ignore invalid clipboard content.
        }
    }

    private fun buildClipboardPanel(root: LinearLayout, p: Palette, keyboardHeight: Int) {
        root.addView(panelHeading("CLIPBOARD HISTORY", p))

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }

        val allClips = getSavedClips()

        if (allClips.isEmpty()) {
            list.addView(panelNote("No saved clips yet.", p))
        } else {
            val colors = intArrayOf(
                Color.rgb(47, 91, 125), Color.rgb(91, 74, 130),
                Color.rgb(47, 112, 101), Color.rgb(137, 83, 75),
                Color.rgb(105, 91, 53), Color.rgb(58, 100, 119)
            )

            allClips.chunked(2).forEachIndexed { rowIndex, pair ->
                val cardRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                pair.forEachIndexed { columnIndex, value ->
                    val selected = value in selectedClips
                    val cardColor = colors[(rowIndex * 2 + columnIndex) % colors.size]

                    val card = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        isClickable = true
                        isFocusable = true
                        setPadding(dp(7), dp(7), dp(7), dp(7))
                        background = rounded(
                            if (selected) p.accent else cardColor,
                            if (selected) Color.WHITE else cardColor,
                            10
                        )
                    }

                    if (clipboardSelectionMode && selected) {
                        val mark = TextView(this).apply {
                            text = "✓ SELECTED"
                            textSize = 9f
                            setTextColor(Color.WHITE)
                            gravity = Gravity.CENTER
                        }
                        card.addView(mark, LinearLayout.LayoutParams(-1, dp(17)))
                    }

                    val previewText = value.trim().split(Regex("\\s+"))
                        .take(8)
                        .joinToString(" ") { word ->
                            if (word.length > 14) word.take(14) + "…" else word
                        }

                    val preview = TextView(this).apply {
                        text = previewText
                        textSize = 12f
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                        maxLines = 4
                        ellipsize = TextUtils.TruncateAt.END
                        setPadding(dp(2), dp(3), dp(2), dp(3))
                    }
                    card.addView(preview, LinearLayout.LayoutParams(-1, 0, 1f))

                    card.setOnClickListener {
                        if (clipboardSelectionMode) {
                            if (selected) selectedClips.remove(value)
                            else selectedClips.add(value)
                            refresh()
                        } else {
                            val ic = currentInputConnection
                            if (ic == null) {
                                Toast.makeText(
                                    this@EmnolyxImeService,
                                    "No active text field.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                ic.commitText(value, 1)
                                clipboardPreview = null
                                clipboardPreviewValue = null
                                clipboardSelectionMode = false
                                selectedClips.clear()
                                panel = "keys"
                                refresh()
                            }
                        }
                    }

                    card.setOnLongClickListener {
                        android.app.AlertDialog.Builder(this@EmnolyxImeService)
                            .setMessage(value)
                            .setPositiveButton("Close", null)
                            .show()
                        true
                    }

                    cardRow.addView(
                        card,
                        LinearLayout.LayoutParams(0, dp(82), 1f).apply {
                            setMargins(dp(3), dp(3), dp(3), dp(3))
                        }
                    )
                }

                if (pair.size == 1) {
                    cardRow.addView(
                        View(this),
                        LinearLayout.LayoutParams(0, dp(82), 1f)
                    )
                }

                list.addView(cardRow, LinearLayout.LayoutParams(-1, dp(88)))
            }
        }

        scroll.addView(
            list,
            ViewGroup.LayoutParams(-1, -2)
        )
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun buildMorePanel(root: LinearLayout, p: Palette, keyboardHeight: Int) {
        root.addView(panelHeading("MORE TOOLS", p))
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        addMoreTool(row, "translate", "Translate", p) { openTranslate() }
        addMoreTool(row, "keyboard", "Symbols", p) { symbols = true; panel = "keys"; refresh() }
        addMoreTool(row, "settings", "Settings", p) {
            startActivity(Intent(this@EmnolyxImeService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        root.addView(row, LinearLayout.LayoutParams(-1, dp(68)))
        root.addView(panelNote("Translate opens an online translation page. Check the text before sending it.", p))
        val back = makePanelButton("Back to keyboard", p) { panel = "keys"; refresh() }
        root.addView(back, LinearLayout.LayoutParams(-1, dp(40)).apply { topMargin = dp(5) })
    }

    private fun addMoreTool(parent: LinearLayout, icon: String, label: String, p: Palette, action: () -> Unit) {
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; isClickable = true; isFocusable = true
            setOnClickListener { action() }
        }
        item.addView(ToolbarIconView(this, icon, p.accent), LinearLayout.LayoutParams(dp(25), dp(25)))
        item.addView(TextView(this).apply { text = label; textSize = 10f; setTextColor(p.foreground); gravity = Gravity.CENTER; setPadding(0, dp(4), 0, 0) })
        parent.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
    }

    private fun panelHeading(text: String, p: Palette) = TextView(this).apply {
        this.text = text; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; letterSpacing = .05f
        setTextColor(p.accent); gravity = Gravity.CENTER; setPadding(dp(2), dp(6), dp(2), dp(5))
    }

    private fun panelNote(text: String, p: Palette) = TextView(this).apply {
        this.text = text; textSize = 9f; setTextColor(p.foreground); gravity = Gravity.CENTER
        setPadding(dp(4), dp(4), dp(4), dp(3))
    }

    private fun makePanelButton(label: String, p: Palette, action: () -> Unit): TextView = TextView(this).apply {
        text = label; textSize = 11f; gravity = Gravity.CENTER; setTextColor(p.foreground)
        background = rounded(p.key, p.accent, 5); setPadding(dp(4), dp(5), dp(4), dp(5))
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }

    private fun togglePanel(value: String) {
        val nextPanel = if (panel == value) "keys" else value

        clipboardSelectionMode = false
        selectedClips.clear()

        panel = nextPanel
        refresh()
    }

    private fun deleteOneCharacter() {
        val ic = currentInputConnection ?: return
        try {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                if (Build.VERSION.SDK_INT >= 24) {
                    ic.deleteSurroundingTextInCodePoints(1, 0)
                } else {
                    ic.deleteSurroundingText(1, 0)
                }
            }
        } catch (_: Exception) {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun playKeyFeedback(key: String) {
        if (prefs.getBoolean("key_click_sound", true)) {
            try {
                val played = if (keyClickSoundLoaded && keyClickSoundId != 0) {
                    (keySoundPool?.play(
                        keyClickSoundId, 1.0f, 1.0f, 1, 0, 1.0f
                    ) ?: 0) != 0
                } else {
                    false
                }

                if (!played) {
                    val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 1.0f)
                }
            } catch (_: Exception) { }
        }

        if (prefs.getBoolean("speak_keys", false)) {
            try {
                val languageTag =
                    prefs.getString("keyboard_language", "en-GB") ?: "en-GB"

                if (speechLanguageTag != languageTag) {
                    keyTextToSpeech?.language = Locale.forLanguageTag(languageTag)
                    speechLanguageTag = languageTag
                }

                val spoken = when (key) {
                    "space" -> {
                        val before = currentInputConnection
                            ?.getTextBeforeCursor(100, 0)?.toString()?.trimEnd().orEmpty()
                        Regex("""[\p{L}\p{M}]+(?:['’\-][\p{L}\p{M}]+)*$""")
                            .find(before)?.value
                    }
                    "⌫" -> "Backspace"
                    "↵" -> "Enter"
                    "⇧" -> "Shift"
                    "?123" -> "Symbols"
                    "ABC" -> "Letters"
                    "," -> "Comma"
                    "." -> "Full stop"
                    else -> key.takeIf {
                        it.length == 1 && it[0].isLetter()
                    }
                }

                if (!spoken.isNullOrBlank()) {
                    keyTextToSpeech?.speak(
                        spoken,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "emnolyx_key"
                    )
                }
            } catch (_: Exception) { }
        }
    }

    private fun handleKey(key: String) {
        playKeyFeedback(key)
        val ic: InputConnection = currentInputConnection ?: return
        when (key) {
            "⌫" -> deleteOneCharacter()
            "↵" -> {
                val editor = currentInputEditorInfo
                val inputType = editor?.inputType ?: InputType.TYPE_NULL
                val imeOptions = editor?.imeOptions ?: 0
                val isMultiline = (inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
                val allowsNewLine =
                    (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

                if (isMultiline || allowsNewLine) {
                    ic.commitText("\n", 1)
                } else {
                    val action = imeOptions and EditorInfo.IME_MASK_ACTION

                    if (action != EditorInfo.IME_ACTION_NONE &&
                        action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                        ic.performEditorAction(action)
                    } else {
                        ic.commitText("\n", 1)
                    }
                }
            }
            "space" -> ic.commitText(" ", 1)
            "⇧" -> { shift = !shift; refresh() }
            "?123" -> { symbols = true; symbolPage = 0; refresh() }
            "ABC" -> { symbols = false; symbolPage = 0; refresh() }
            "1/2" -> { symbolPage = 0; refresh() }
            "2/2" -> { symbolPage = 1; refresh() }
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

    private fun languageLabel(tag: String): String = when (tag) {
        "rw-RW" -> "Kinyarwanda"
        "fr-FR" -> "Français"
        "sw-KE" -> "Kiswahili"
        else -> "English (UK)"
    }

    private fun startVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Banza wemere microphone muri EMNOLYX Keyboard Studio.", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("show_microphone", true))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Nta Speech Recognition service iboneka kuri telefone.", Toast.LENGTH_LONG).show()
            return
        }
        stopVoiceInput(false)
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    Toast.makeText(this@EmnolyxImeService, "Vuga ubu...", Toast.LENGTH_SHORT).show()
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    Toast.makeText(this@EmnolyxImeService, "Voice typing ntiyagenze. Reba microphone na language ya Speech service.", Toast.LENGTH_LONG).show()
                    stopVoiceInput(false)
                }
                override fun onResults(results: android.os.Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) currentInputConnection?.commitText("$spoken ", 1)
                    stopVoiceInput(false)
                }
                override fun onPartialResults(partialResults: android.os.Bundle?) {}
                override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.getString("keyboard_language", "en-GB") ?: "en-GB")
            }
            try { recognizer.startListening(intent) } catch (_: Exception) {
                Toast.makeText(this, "Speech service yanze gutangira.", Toast.LENGTH_LONG).show()
                stopVoiceInput(false)
            }
        }
    }

    private fun stopVoiceInput(showToast: Boolean) {
        try { speechRecognizer?.stopListening(); speechRecognizer?.cancel(); speechRecognizer?.destroy() } catch (_: Exception) { }
        speechRecognizer = null
        if (showToast) Toast.makeText(this, "Voice typing ihagaritswe.", Toast.LENGTH_SHORT).show()
    }

    private fun openTranslate() {
        val ic = currentInputConnection
        val selected = ic?.getSelectedText(0)?.toString()?.takeIf { it.isNotBlank() }
        val beforeCursor = ic?.getTextBeforeCursor(500, 0)?.toString()?.takeIf { it.isNotBlank() }
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = if (clipboard.hasPrimaryClip() && (clipboard.primaryClip?.itemCount ?: 0) > 0) {
            clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        } else null
        val text = selected ?: beforeCursor ?: clipText.orEmpty()
        val target = prefs.getString("translate_language", "en") ?: "en"
        val url = "https://translate.google.com/?sl=auto&tl=$target&text=${Uri.encode(text)}&op=translate"
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { Toast.makeText(this, "Ntabwo browser iboneka.", Toast.LENGTH_SHORT).show() }
    }

    private fun styleText(input: String, style: String): String {
        val decoratedBase = style.substringBefore("_underline").substringBefore("_strike").substringBefore("_doubleline").substringBefore("_fullwidth").substringBefore("_smallcaps").substringBefore("_circled").substringBefore("_parenthesized")
        val bases = mapOf(
            "bold" to (0x1D400 to 0x1D41A), "italic" to (0x1D434 to 0x1D44E), "bold_italic" to (0x1D468 to 0x1D482),
            "script" to (0x1D49C to 0x1D4B6), "bold_script" to (0x1D4D0 to 0x1D4EA), "fraktur" to (0x1D504 to 0x1D51E),
            "bold_fraktur" to (0x1D56C to 0x1D586), "double" to (0x1D538 to 0x1D552), "sans" to (0x1D5A0 to 0x1D5BA),
            "sans_bold" to (0x1D5D4 to 0x1D5EE), "sans_italic" to (0x1D608 to 0x1D622),
            "sans_bold_italic" to (0x1D63C to 0x1D656), "mono" to (0x1D670 to 0x1D68A)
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
        val from = "0123456789+-=()"; val to = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾"; val i = from.indexOf(cp.toChar())
        return if (i >= 0) to[i].code else cp
    }
    private fun subscript(cp: Int): Int {
        val from = "0123456789+-=()"; val to = "₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎"; val i = from.indexOf(cp.toChar())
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


    private inner class LoveAnimationView(
        context: Context,
        private val themeKey: String
    ) : View(context) {

        private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val heartPath = Path()
        private var attached = false
        private val startedAt = System.currentTimeMillis()

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            attached = true
            invalidate()
        }

        override fun onDetachedFromWindow() {
            attached = false
            super.onDetachedFromWindow()
        }

        private fun drawHeart(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
            heartPath.reset()
            heartPath.moveTo(0f, size * 0.35f)
            heartPath.cubicTo(-size * 0.9f, -size * 0.25f, -size * 0.55f, -size * 0.9f, 0f, -size * 0.42f)
            heartPath.cubicTo(size * 0.55f, -size * 0.9f, size * 0.9f, -size * 0.25f, 0f, size * 0.35f)

            particlePaint.color = color
            particlePaint.style = Paint.Style.FILL
            canvas.save()
            canvas.translate(x, y)
            canvas.drawPath(heartPath, particlePaint)
            canvas.restore()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val elapsed = (System.currentTimeMillis() - startedAt) / 1000f
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            val primary = when (themeKey) {
                "love_falling" -> Color.rgb(255, 105, 145)
                "love_rising" -> Color.rgb(255, 145, 190)
                "love_purple" -> Color.rgb(190, 125, 255)
                "love_rose" -> Color.rgb(255, 155, 190)
                else -> Color.rgb(255, 205, 95)
            }

            val secondary = when (themeKey) {
                "love_purple" -> Color.rgb(135, 85, 220)
                "love_gold" -> Color.rgb(220, 160, 55)
                else -> Color.rgb(255, 190, 210)
            }

            for (i in 0 until 13) {
                val seed = i * 0.618f
                val x = ((seed * 1.73f + .13f) % 1f) * w
                val speed = .035f + (i % 4) * .012f
                val phase = (seed * .91f) % 1f
                val direction = if (themeKey == "love_falling") 1f else -1f
                val progress = ((phase + elapsed * speed) % 1f)
                val y = if (direction > 0f) progress * h else (1f - progress) * h
                val sway = kotlin.math.sin((elapsed * 1.1f + i.toFloat()).toDouble()).toFloat() * dp(5)
                val size = dp(3 + (i % 3)).toFloat()
                val alpha = (105 + 90 * (0.5f + 0.5f * kotlin.math.sin((elapsed * 1.5f + i).toDouble()).toFloat())).toInt().coerceIn(45, 195)
                val color = Color.argb(alpha, Color.red(primary), Color.green(primary), Color.blue(primary))

                if (themeKey == "love_purple") {
                    particlePaint.color = Color.argb(alpha, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                    particlePaint.style = Paint.Style.FILL
                    canvas.drawCircle(x + sway, y, size * 1.25f, particlePaint)
                    particlePaint.color = Color.argb(alpha / 3, 210, 165, 255)
                    canvas.drawCircle(x + sway, y, size * 2.2f, particlePaint)
                } else if (themeKey == "love_rose") {
                    particlePaint.color = color
                    particlePaint.style = Paint.Style.FILL
                    canvas.drawCircle(x + sway, y, size * .65f, particlePaint)
                    canvas.drawCircle(x - sway, y + dp(9), size * .4f, particlePaint)
                } else {
                    drawHeart(canvas, x + sway, y, size, color)
                }
            }

            if (attached) postInvalidateDelayed(90L)
        }
    }

    private inner class HeartPatternView(
        context: Context,
        private val themeKey: String
    ) : View(context) {

        private val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val heartPath = Path()

        private val positions = listOf(
            .08f to .12f, .24f to .08f, .43f to .16f, .63f to .09f,
            .84f to .15f, .96f to .34f, .76f to .32f, .52f to .38f,
            .29f to .31f, .09f to .48f, .20f to .68f, .43f to .58f,
            .65f to .69f, .88f to .57f, .96f to .84f, .73f to .91f,
            .48f to .83f, .27f to .92f, .06f to .86f
        )

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawColor(Color.BLACK)

            val colors = when (themeKey) {
                "hearts_green" -> listOf(
                    Color.rgb(40, 220, 105),
                    Color.rgb(125, 245, 165),
                    Color.rgb(20, 155, 75)
                )
                "hearts_pink" -> listOf(
                    Color.rgb(255, 105, 205),
                    Color.rgb(190, 105, 255),
                    Color.rgb(245, 165, 225)
                )
                else -> listOf(
                    Color.rgb(255, 55, 85),
                    Color.rgb(220, 25, 55),
                    Color.rgb(255, 135, 150)
                )
            }

            positions.forEachIndexed { index, position ->
                val size = dp(7 + index % 4).toFloat()
                val x = width * position.first
                val y = height * position.second

                heartPath.reset()
                heartPath.moveTo(0f, size * .35f)
                heartPath.cubicTo(-size * .9f, -size * .25f, -size * .55f, -size * .9f, 0f, -size * .42f)
                heartPath.cubicTo(size * .55f, -size * .9f, size * .9f, -size * .25f, 0f, size * .35f)

                val color = colors[index % colors.size]
                heartPaint.color = Color.argb(125, Color.red(color), Color.green(color), Color.blue(color))
                heartPaint.style = Paint.Style.FILL

                canvas.save()
                canvas.translate(x, y)
                canvas.drawPath(heartPath, heartPaint)
                canvas.restore()
            }
        }
    }

    private inner class ToolbarIconView(context: Context, private val kind: String, private val color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = this@ToolbarIconView.color; style = Paint.Style.STROKE; strokeWidth = dp(2).toFloat(); strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val sx = width / 24f; val sy = height / 24f
            canvas.save(); canvas.scale(sx, sy)
            when (kind) {
                "emoji" -> {
                    canvas.drawCircle(12f, 12f, 8f, paint); paint.style = Paint.Style.FILL
                    canvas.drawCircle(9f, 10f, 1f, paint); canvas.drawCircle(15f, 10f, 1f, paint)
                    paint.style = Paint.Style.STROKE; val mouth = Path().apply { moveTo(8f, 14f); quadTo(12f, 18f, 16f, 14f) }; canvas.drawPath(mouth, paint)
                }
                "clipboard" -> {
                    canvas.drawRoundRect(RectF(5f, 5f, 19f, 21f), 2f, 2f, paint)
                    canvas.drawRoundRect(RectF(9f, 3f, 15f, 7f), 1.5f, 1.5f, paint)
                    canvas.drawLine(8f, 11f, 16f, 11f, paint); canvas.drawLine(8f, 15f, 16f, 15f, paint)
                }
                "keyboard" -> {
                    canvas.drawRoundRect(RectF(2f, 5f, 22f, 19f), 2f, 2f, paint)
                    for (y in listOf(9f, 13f, 17f)) for (x in listOf(6f, 10f, 14f, 18f)) canvas.drawCircle(x, y, .65f, paint)
                }
                "delete" -> {
                    canvas.drawLine(5f, 7f, 19f, 7f, paint)
                    canvas.drawLine(9f, 4f, 15f, 4f, paint)
                    canvas.drawRoundRect(RectF(7f, 8f, 17f, 20f), 1.5f, 1.5f, paint)
                    canvas.drawLine(10f, 11f, 10f, 17f, paint)
                    canvas.drawLine(14f, 11f, 14f, 17f, paint)
                }
                "fonts" -> {
                    paint.style = Paint.Style.FILL; paint.textSize = 16f; paint.typeface = Typeface.create("serif", Typeface.BOLD)
                    canvas.drawText("Aa", 2f, 18f, paint); paint.style = Paint.Style.STROKE
                }
                "voice" -> {
                    canvas.drawRoundRect(RectF(9f, 3f, 15f, 15f), 3f, 3f, paint)
                    canvas.drawArc(RectF(5f, 7f, 19f, 20f), 0f, 180f, false, paint)
                    canvas.drawLine(12f, 20f, 12f, 22f, paint); canvas.drawLine(8f, 22f, 16f, 22f, paint)
                }
                "settings" -> {
                    canvas.drawCircle(12f, 12f, 4f, paint)
                    for (angle in 0..7) {
                        val a = Math.toRadians((angle * 45).toDouble()); val x1 = 12f + (6f * kotlin.math.cos(a)).toFloat(); val y1 = 12f + (6f * kotlin.math.sin(a)).toFloat()
                        val x2 = 12f + (9f * kotlin.math.cos(a)).toFloat(); val y2 = 12f + (9f * kotlin.math.sin(a)).toFloat()
                        canvas.drawLine(x1, y1, x2, y2, paint)
                    }
                }
                "translate" -> {
                    paint.style = Paint.Style.FILL; paint.textSize = 10f; paint.typeface = Typeface.DEFAULT_BOLD
                    canvas.drawText("A", 2f, 11f, paint); canvas.drawText("文", 11f, 20f, paint); paint.style = Paint.Style.STROKE
                    canvas.drawLine(3f, 14f, 11f, 14f, paint)
                }
                else -> {
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(5f, 12f, 1.6f, paint); canvas.drawCircle(12f, 12f, 1.6f, paint); canvas.drawCircle(19f, 12f, 1.6f, paint)
                    paint.style = Paint.Style.STROKE
                }
            }
            paint.style = Paint.Style.STROKE
            canvas.restore()
        }
    }
}
