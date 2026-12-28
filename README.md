# EMNOLYX KEYBOARD PRO 1.1.0

Android Input Method Editor (IME), designed for a clean QWERTY typing experience.

## Included in this source revision
- Android IME service with QWERTY and symbols layouts.
- Dedicated space key, backspace, shift, punctuation, and editor-action aware Enter key.
- Six selectable themes: Royal Gold, Neon Purple, Blue Crystal, Love Pink, Classic White, and Midnight Black.
- Twenty-five selectable text treatments. Unicode mathematical alphabets support basic Latin letters; unsupported characters, including many accented letters, remain unchanged. Decorative combining marks are included as optional styles.
- Emoji panel with common categories. Emoji appearance depends on the Android device font.
- Clipboard paste shortcut (uses the current Android clipboard item; it is not a clipboard history manager).
- User settings for theme, key size, vibration, and sentence auto-capitalization.
- IME locale declarations for English, French, Kiswahili, and Kinyarwanda. The current release provides a Latin QWERTY layout; it does not yet include dictionaries, predictive text, or language-specific autocorrect.
- Core key input works locally. No network permission is requested.

## Not included yet
Translation, GIF/sticker search, custom photo backgrounds, floating/one-handed mode, predictive suggestions, full clipboard history, and custom sound packs are not implemented in this release.

## Build
Use the included GitHub Actions workflow to build a debug APK in the cloud. The source has not been device-tested in this package; install the APK on a test device and verify typing in messaging, browser, password, search, and multiline fields before daily use.
