# NOVA AI KEYBOARD - Stage 1 report

Date: 2026-12-26
Version: 1.0.0-stage1
Scope: Stage 1 (Foundation) only. Stages 2-8 are not started.

## 1. Development environment found

| Item | State before work |
| --- | --- |
| JDK | Not installed |
| Android SDK | Not installed |
| Gradle | Not installed |
| Android Studio | Not installed |
| Device or emulator | None attached (`adb devices` shows no device) |
| Internet | Available |

A temporary build toolchain was installed in `%TEMP%\nova-tc`:

- Temurin JDK 17.0.21.1
- Android SDK command-line tools, `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`
- Gradle 8.10.2 (used to generate the project Gradle wrapper)

This toolchain is temporary. Android Studio supplies its own JDK and SDK.

## 2. Technology and versions

- Kotlin 2.0.21, Gradle 8.10.2 (wrapper), Android Gradle Plugin 8.7.3
- Jetpack Compose (BOM 2024.12.01), Material 3
- Hilt 2.52 with KSP
- minSdk 26 (Android 8.0), compileSdk 35, targetSdk 35
- JUnit 4 for unit tests

The latest stable SDK in this environment is API 35 (Android 15). API 36 was not installed.

## 3. Project structure

```
settings.gradle.kts
build.gradle.kts
gradle.properties
gradle/libs.versions.toml          version catalog
gradlew / gradlew.bat              Gradle wrapper
gradle/wrapper/                    wrapper jar + properties
app/
  build.gradle.kts
  src/main/AndroidManifest.xml
  src/main/java/com/nova/aikeyboard/
    NovaApplication.kt             @HiltAndroidApp
    MainActivity.kt                @AndroidEntryPoint, Compose host
    KeyboardSetup.kt               reads real IME state, opens system settings
    ui/NovaHomeScreen.kt           setup status, buttons, test text field
  src/main/res/...                 strings, theme, adaptive launcher icon
keyboard/
  build.gradle.kts
  src/main/AndroidManifest.xml     IME service declaration
  src/main/res/xml/method.xml      input-method metadata, en_US subtype
  src/main/res/values/strings.xml
  src/main/java/com/nova/aikeyboard/keyboard/
    NovaInputMethodService.kt      InputMethodService + Compose input view
    KeyboardController.kt          keyboard state machine
    ShiftState.kt                  OFF / ON / CAPS_LOCK
    TextEditor.kt                  editing interface
    InputConnectionEditor.kt       InputConnection implementation
    SensitiveInput.kt              password field detection
    InputViewLifecycleOwner.kt     lifecycle owner for Compose in a service
    ui/KeyboardScreen.kt           QWERTY keyboard UI
  src/test/java/com/nova/aikeyboard/keyboard/
    KeyboardControllerTest.kt      13 tests
    InputLogicTest.kt              6 tests
designsystem/
  build.gradle.kts
  src/main/java/com/nova/aikeyboard/designsystem/theme/NovaTheme.kt
docs/STAGE_1_REPORT.md             this report
```

Modules `:ai`, `:translation`, `:emoji`, `:voice`, `:data`, `:core` are not created yet.
They belong to later stages and will be added when they contain real code.

## 4. What is implemented

- A registered Android IME: `NovaInputMethodService` with
  `BIND_INPUT_METHOD`, the `android.view.InputMethod` intent filter and
  `method.xml` metadata (English US subtype, settings activity = MainActivity).
- Compose keyboard view (NOVA DARK tokens): AMOLED black background, rounded
  keycaps, violet-to-blue Enter key, pressed key state.
- English QWERTY layout:
  - Letters QWERTYUIOP / ASDFGHJKL / ZXCVBNM
  - Shift: tap toggles one-shot uppercase; long press toggles Caps Lock
    (a small accent bar shows Caps Lock). One-shot shift turns off after the
    next character.
  - Backspace, Enter, Space, comma, period, cursor left, cursor right.
- Text editing through `InputConnection`:
  - `commitText`: replaces the current selection (selection-aware insertion).
  - Backspace: deletes the selection, or one code point before the cursor
    (`deleteSurroundingTextInCodePoints`, fallback `deleteSurroundingText`).
  - Cursor left/right: moves by code points, never splits surrogate pairs;
    with a selection, collapses the selection to its start or end;
    falls back to D-pad key events when the field gives no extracted text.
  - Enter: sends the field's editor action (Done / Send / Go / Search) when
    the field defines one; otherwise inserts a newline.
- Password-field detection (`TYPE_TEXT_VARIATION_PASSWORD`, `WEB_PASSWORD`,
  `VISIBLE_PASSWORD`, `TYPE_NUMBER_VARIATION_PASSWORD`) sets
  `KeyboardController.isSensitiveField`. No text is stored or sent anywhere in
  Stage 1.
- Compose lifecycle owner so Compose can run inside `InputMethodService`.
- Launcher app: real setup status (enabled / selected, read from the system),
  buttons that open the Android keyboard settings and the keyboard picker, and
  a text field to try the keyboard.
- The APK has no INTERNET permission and no network code. The only
  permission in the manifest is the self permission
  `com.nova.aikeyboard.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, added by
  androidx.core for its internal broadcast receiver.

## 5. Checks that were run

| Check | Result |
| --- | --- |
| `gradle :keyboard:testDebugUnitTest` | PASS - 19 tests, 0 failures, 0 errors (13 KeyboardControllerTest, 6 InputLogicTest) |
| `gradle :app:assembleDebug` | PASS - BUILD SUCCESSFUL |
| APK output | `app/build/outputs/apk/debug/app-debug.apk`, 9,758,230 bytes |
| APK manifest dump (`aapt2`) | IME service, `BIND_INPUT_METHOD`, `android.view.InputMethod`, `android.view.im` meta-data present |
| `adb devices` | No device attached |

Test coverage:
- Keyboard state machine: lowercase typing, Shift one-shot, Shift toggle,
  Caps Lock on/off, Shift + space, punctuation, delegation of Backspace, Enter
  and cursor keys, password field flag, reset on finish input.
- Code-point cursor movement: ASCII, boundaries, surrogate pairs (emoji).
- Sensitive input type detection.

## 6. What is NOT verified

There was no Android device and no emulator, so the following are NOT tested
and must not be treated as working:

- The keyboard in the system keyboard list and selection as default keyboard.
- Typing in WhatsApp, Telegram, Instagram, Chrome, Google Search, Messages,
  Notes or any other app.
- On-screen rendering of the Compose keyboard inside the IME window. The UI
  code compiles and the APK builds, but it was not viewed or typed on.
- Shift, Caps Lock, cursor keys, Enter and backspace behavior in real fields.
  The logic is unit tested with a fake editor; the InputConnection path is not
  exercised on a device.
- Password field behavior in real apps.
- Landscape mode, keyboard height on small screens, startup time, memory and
  battery use on the Redmi Note 13 Pro 5G (Android 16 / HyperOS).

The first device test should check that the keyboard opens, that keys insert
text, and that Enter, backspace and cursor keys work in a multi-line field.

## 7. What remains

- Stage 2: number and symbol layouts, clipboard, themes, haptic feedback, key
  sounds, keyboard height/size settings, settings storage.
- Stage 3: emoji database, picker, search, favorites, recents, skin tones.
- Stage 4: voice typing (SpeechRecognizer, microphone permission).
- Stage 5: Tanglish engine with a real AI/translation provider and test data.
- Stage 6: AI assistant tools, result preview, accept/reject/edit.
- Stage 7: encrypted API key storage, privacy controls, history deletion,
  performance work.
- Stage 8: full test run, signed release APK, AAB, installation guide and
  release notes.
- Not produced yet: signed release APK, AAB, privacy policy screen, local AI
  history, AI provider configuration.

## 8. How to build

Android Studio: open the project folder, let Gradle sync, then Run `app`.

Command line (the environment variables point to a JDK 17 and an Android SDK
that has platform 35 and build-tools 35.0.0):

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
./gradlew :keyboard:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Install on a device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open the app, tap "Keyboard settings", enable "NOVA AI Keyboard", tap
"Choose keyboard" and select it.
