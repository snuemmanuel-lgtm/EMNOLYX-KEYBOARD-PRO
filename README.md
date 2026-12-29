# EMNOLYX KEYBOARD PRO 3.0.0

A native Android Input Method Editor (IME) redesigned around a Samsung-style compact keyboard layout.

## Keyboard layout
- A permanent number row above the QWERTY letters.
- QWERTY rows, Shift, Backspace, symbols, comma, full-width Space and editor-action-aware Enter.
- A slim, icon-only toolbar (Emoji, Clipboard, Keyboard, Fonts, Microphone, Settings and More); toolbar controls are not presented as cards.
- Solid, high-contrast key colors. Royal Gold uses a black base, vivid yellow letter keys, amber number keys and white special keys. Other themes replace the key colors rather than using transparent overlays.
- Emoji picker remains an open grid without square emoji cards.

## Personalization
- Ten selectable color themes.
- Fifty Unicode text styles. These are text transformations, not installed phone fonts. Unsupported accented letters remain unchanged.
- Persistent controls for keyboard height (240–370 dp), keyboard width (80–100%) and key label size (14–28 sp). Values are applied when the keyboard is reopened.
- Keyboard language labels: English (UK), Kinyarwanda, French and Kiswahili. The layout remains Latin QWERTY.

## Voice typing and translation
- Voice typing uses Android SpeechRecognizer. The user must grant microphone permission in Keyboard Studio. Actual language availability depends on the speech recognition service installed on the phone; Kinyarwanda recognition is not guaranteed by this app. Speech recognition may use online services depending on the provider and device settings.
- Translate opens Google Translate in a browser using selected text or the current clipboard text. It is an online hand-off, not an embedded/offline translator; the user reviews and copies the translated result back.

## Privacy and limitations
- Ordinary key input, theme choice and size preferences are processed/stored locally by this app.
- Voice recognition is handled by the selected Android speech service. Translation sends text to the external translation website only when the user taps Translate.
- No predictive typing, dictionary/autocorrect, GIF search, full clipboard history, photo background, floating mode or one-handed mode is included in this release.

## Build and test
The GitHub Actions workflow builds a debug APK in the cloud. This source package has not yet been built or tested on a physical phone. After a successful cloud build, test number row, all letter keys, Shift, Backspace, Space, Enter, emoji, font selection, themes, size controls, voice typing permission and translation hand-off in multiple apps.
