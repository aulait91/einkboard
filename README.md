# einkboard

<img src="docs/images/icon.svg" alt="einkboard wired keyboard icon" width="88">

[한국어](README.ko.md) · [Download v1.0.0](https://github.com/aulait91/einkboard/releases/download/v1.0.0/einkboard-v1.0.0.apk) · [Release notes](https://github.com/aulait91/einkboard/releases/tag/v1.0.0)

einkboard is an offline Android keyboard for typing English and Korean on E Ink readers. Its monochrome keys keep a fixed touch boundary. A black bar inside the pressed key gives feedback while the letter stays in place.

![English keyboard on BOOX Page](docs/images/english.png)

## Install

1. Download the signed APK from the release above. On Android 9 or later, allow the app opening the APK to install it if prompted.
2. Open **einkboard** from the app drawer. Open input method management, enable einkboard, and review Android’s keyboard warning.
3. Use the input method picker to select **einkboard**. Keep your previous keyboard enabled. You can return to it from the same picker.

## Type

| Control | Behavior |
|---|---|
| 한/영 | Tap to switch between English QWERTY and your last Korean layout. Hold to choose standard two-set (두벌식) or single-vowel (단모음). Tap a row or drag to it and release. |
| Shift in English | Tap once for one uppercase letter, twice for Caps Lock, and once more for lowercase. The second tap has no time limit. |
| Backspace | Tap to undo one composing step or delete committed text. Hold for repeat deletion after 450 ms at 80 ms intervals. |
| Symbols | Switch between two pages of 54 symbols. Use the letter key to return to the previous layout. |
| Single-vowel input | Repeat a consonant or vowel to form its doubled or modified version. Adjust the interval in settings from 150 to 600 ms in 50 ms steps. Default 300 ms. |

The number row is present on all five regular layouts. Bottom controls and Backspace share their positions. Number, decimal, signed, telephone and PIN fields use dedicated pads. Enter follows the editor's search, go, done or newline action. Selection replacement and editing inside a sentence are supported.

[Two-set](docs/images/dubeol.png) · [Single-vowel](docs/images/danmoeum.png) · [Symbol page 1](docs/images/symbols-1.png) · [Page 2](docs/images/symbols-2.png) · [Layout picker](docs/images/chooser.png) · [Key feedback](docs/images/black-bar.png) · [Settings](docs/images/settings.png)

## Compatibility and privacy

Minimum Android 9 (API 28). The approved keyboard was tested and used on BOOX Poke2 (Android 9) and BOOX Page (Android 11). Panel refresh, ghosting and the preferred repeat interval vary by device and user. The keyboard uses fixed touch targets and offers no predictions or autocomplete. Some EinkBro webpage editors failed on the Poke2 with both einkboard and KeliBoard. The cause is unknown. Input in Kyobo eBook and Kyobo Electronic Library is unverified.

The APK requests zero permissions and works offline. Input and clipboard history are not collected. [Privacy](PRIVACY.md)

## Build

Use JDK 25 (tested) and Android SDK Platform 37 (Build Tools 36.0.0). Set `ANDROID_HOME` or configure the SDK in Android Studio. From the repository root run:

```sh
./gradlew testDebugUnitTest assembleDebug
./gradlew assembleRelease
```

On Windows use `gradlew.bat`. An ASCII-only checkout path is recommended for Windows test workers. Debug output is under `app/build/outputs/apk/debug/` and includes a disposable test editor. Release output is under `app/build/outputs/apk/release/` and exposes just the settings launcher. The local release build is unsigned. Sign your own build for installation. Updating an existing official installation requires the official signing identity.

## Credits

The Korean composer uses three unchanged Kotlin files from YEONFEEL Keyboard. einkboard supplies its own Android input integration, UI and touch handling. [Upstream source](https://github.com/YEONFEEL96/yeonfeel-keyboard/tree/0ca6320df29d5bada2a3c29b7271046e66fe6710) · [Third-party notices](THIRD_PARTY_NOTICES.md) · [Apache License 2.0](LICENSE)
