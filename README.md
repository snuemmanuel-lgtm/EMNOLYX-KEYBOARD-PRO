# EMNOLYX KEYBOARD PRO 2.0.1

A native Android Input Method Editor (IME) with a QWERTY layout.

## Included
- QWERTY and symbols layouts with shift, punctuation, backspace, space, and editor-action aware Enter.
- Ten selectable color themes: Royal Gold, Neon Purple, Blue Crystal, Love Pink, Classic White, Midnight Black, Emerald Green, Sunset Orange, Crystal Cyan, and Rose Gold.
- Fifty selectable text styles and combinations. These are Unicode text transformations, not installed system fonts. Unicode coverage varies; unsupported characters, including many Kinyarwanda/French accented letters, remain unchanged.
- Emoji picker with common categories.
- Clipboard paste shortcut for the current Android clipboard item (not clipboard history).
- Settings for theme, key size, vibration, and sentence auto-capitalization.
- IME locale declarations for English, French, Kiswahili, and Kinyarwanda. The keyboard currently uses a Latin QWERTY layout and does not provide dictionaries, predictive text, or language-specific autocorrect.
- Core key input is local; no network permission is requested.

## Not included yet
Translation, GIF/sticker search, custom photo backgrounds, floating/one-handed mode, predictive suggestions, full clipboard history, and custom sound packs.

## Build and test
The GitHub Actions workflow builds a debug APK in the cloud. This source package has not yet been built or tested on a physical device. After a successful cloud build, test typing in messaging, browser, password, search, and multiline fields before relying on it daily.
