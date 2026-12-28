# EMNOLYX KEYBOARD PRO — development build

This project is an upgraded native Android InputMethodService starter for EMNOLYX KEYBOARD.

## Included in this iteration
- Native Android IME with a refined QWERTY layout.
- Six local themes: Royal Gold, Neon Purple, Blue Crystal, Love Pink, Classic White and Midnight Black.
- Premium / Compact keyboard sizing.
- Working settings screen with persistent theme, size, vibration, auto-capitalization preference and love-effect preference.
- Font-style panel for newly typed Latin letters (normal, bold, italic, script, double-struck and monospace).
- Emoji panel with curated emoji rows.
- Clipboard button that pastes the current Android clipboard item.
- Optional key vibration.
- Settings are stored locally with SharedPreferences.

## Important limitations
This is a development iteration, not a release-ready keyboard. It has not yet been built and tested on a physical device in this environment.
- Auto-capitalization and love-effect preferences are saved but their full behavior/animation is not implemented yet.
- Clipboard is current-item paste only, not a clipboard history manager. Android limits background clipboard access.
- GIF search, translation, photo backgrounds, floating/one-handed layouts, language switching, predictive text and full accessibility testing remain future work.
- Unicode styled letters do not exist for every language character; unsupported characters remain unchanged. Some apps/fonts may display Unicode styles differently.

## Build
Use Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17, Gradle 8.9, Android SDK platform 35 and build-tools 35.0.0.
Build with:
`gradle --no-daemon assembleDebug`

The APK output is:
`app/build/outputs/apk/debug/app-debug.apk`

## Install and enable
1. Install the APK.
2. Open EMNOLYX Keyboard.
3. Enable it in Android keyboard settings.
4. Select EMNOLYX Keyboard from the input-method picker.
5. Test typing in a notes app before using it in important messages.
