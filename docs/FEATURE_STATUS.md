# NOVA AI KEYBOARD - feature status (v1.0.0-alpha2)

Date: 2026-12-26. Build: debug, versionName 1.0.0-alpha2, versionCode 2.

## Implemented and unit tested

| Area | What is real | Tests |
| --- | --- | --- |
| Keyboard engine | QWERTY, Shift, Caps Lock, backspace, Enter, cursor keys, selection-aware editing (Stage 1) | 19 tests |
| Numbers / symbols | `?123` and `=\<` layouts, digits, symbols, `ABC` back | 1 controller test |
| Toolbar | AI, Grammar, Translate, Rewrite, Reply, Tone, Voice, Emoji, Clipboard, Settings (opens app) | builds only |
| Word suggestions | Offline prefix completion from a built-in English word list; off in password fields | 12 tests |
| AI tools | Grammar, Spelling, Rewrite, Paraphrase, Summarize, Expand, Shorten, AI Reply, 8 tones, 4 translation directions; preview with Insert / Reject | 11 tests (prompts, parsing, URLs, error messages) |
| AI providers | Google Gemini, OpenAI, OpenAI-compatible via Retrofit + OkHttp; timeouts; HTTP error messages; connection test | 11 tests (logic only, no live call tested) |
| Tanglish | Tanglish -> English, Tamil -> English, English -> Tamil, Mixed -> English prompts with example dataset; direction detector | 5 tests |
| Emoji | 9 categories, search, recent, frequent, favorites, skin tones, search history, multi-code-point emoji | 7 tests |
| Voice | Android SpeechRecognizer, permission activity, partial results, error messages, en-IN / en-US / ta-IN selection; hold-to-speak mic shows an animated aurora disc, wave rings and a wavy sound line | 5 tests (error mapping only); aurora mic viewed on phone |
| Clipboard | Panel reads the system clipboard only when opened; tap to paste | builds only |
| Themes | NOVA Dark, Pure Black, Midnight Purple, Ocean Blue, Minimal Grey, Typewriter, Frosted Glass, Liquid Glass (fluid background with Aurora / Ocean / Sunset / Candy colour sets); custom accent; key opacity; height (Compact/Standard/Tall); corner radius | Typewriter and Frosted Glass viewed on phone; Liquid Glass and fluid colours built only |
| Feedback | Haptics with strength (Vibrate API), key sound toggle; Typewriter theme plays its own mechanical key click (SoundPool, `res/raw/typewriter_key.wav`) | builds only; typewriter sound play seen in phone log |
| Settings / data | DataStore preferences; Room AI history; Keystore-encrypted API key store | builds only |
| App screens | Home/setup, AI provider, keyboard look & feel with live preview, AI history, Privacy, About | builds only |

## Not implemented or not verified

- No device test of this build yet. AI panels, Translate, emoji picker, clipboard, voice typing,
  themes, haptics and the app screens were not run on a phone.
- Live OpenAI request with the user's key was tried from the build PC: the key is valid (`/v1/models` returns 200), but chat completions return HTTP 429 `insufficient_quota` (no credits left). Gemini, other models and real Tanglish / Tamil output quality are not verified yet.
- The app now shows a clear "No credits left" message for this case, detects an OpenAI key saved while Gemini is selected (and switches provider), and saves a pasted key before running the connection test.
- Voice typing was not run on a device. Tamil and offline recognition depend on the installed
  speech service.
- AI result editing happens in the text field after Insert. The preview panel itself is read-only.
- Word suggestions complete the current word only; there is no next-word prediction.
- No custom background image; custom colours are limited to the accent colour.
- No on-device AI model. AI tools need a provider and internet.
- Signed release APK and AAB are built (v1.0.0-alpha2) and verified with apksigner. Install guide: docs/INSTALL_GUIDE.md. The release APK was not installed or run on a phone yet.
- Separate splash, welcome, onboarding and language/emoji settings screens are not built.
- Room and DataStore have no automated tests (they need Android).
- Tanglish dialect coverage is not evaluated. The prompt has 5 reference examples only.

## Design update (v1.0.0-alpha4)

- Keyboard redrawn in the reference image style: black background, dark rounded keys without borders, 1-0 number row above QWERTY, uppercase key labels, clean text-only suggestion row, gradient AI icon toolbar (AI tools, Grammar, Rewrite, Translate), white outline emoji / clipboard / more / mic icons, emoji key in the bottom row, "English (United States)" space bar, purple search / enter key, and a bottom strip with hide-keyboard and globe (keyboard picker) buttons.
- The "..." toolbar icon opens a More panel with AI Reply, Tone, Grammar, Rewrite, Translate and Settings.
- The action key shows a search icon in Search / Go fields and a return arrow in other fields.
- Default key row height is now 42dp (Compact 38, Tall 48) and the default corner radius is 9dp.
- Not viewed on a phone yet. The new look was only checked by compile and unit tests (64 tests pass).

## Model fix (v1.0.0-alpha5)

- Google retired `gemini-2.5-flash` for new API users (HTTP 404). The Gemini default model is now `gemini-3.5-flash-lite`, as Google's error message recommends.
- Saved settings that still hold an old Gemini model (2.5 / 2.0 / 1.5) are moved to the new default when settings are read.
- The app home screen now refreshes "Selected as keyboard" when the window gets focus again, because switching keyboards can happen without an activity resume.
- Not tested with a live Gemini request from the build PC (no Gemini key here). Tested by build + 64 unit tests only.

## Gemini live test (v1.0.0-alpha6)

- A live Gemini request with the user's key was verified from the build PC using the same URL and JSON body as the app: `gemini-3.5-flash-lite` returned HTTP 200, and Tanglish -> English for "naan inniku college pogala" returned "I didn't go to college today."
- New Gemini AI Studio keys can start with `AQ.`. The app now detects this prefix for provider auto-switch and wrong-provider warnings, like `AIza` keys.
- Not tested on a phone.

## iOS emoji font (2026-12-28)

- The iOS emoji style now draws with the real iOS 26.4 emoji font (`Apple MFFM Color Emoji`, 35.3 MB,
  from the `Magisk_iOS_Emoji_26.4.zip` pack by Keinta15, `system/fonts/NotoColorEmoji.ttf`).
- The font is bundled at `emoji/src/main/assets/fonts/ios_emoji.ttf`. The Twemoji PNG pack (4,009 files),
  `Emoji.artwork`, `EmojiCatalog.artworkCandidates` and the Twemoji licence files are removed.
- Emoji style setting: `iOS emoji` (default, `EmojiStyle.IOS`) and `System emoji`. Old saved `IOS_ARTWORK`
  values fall back to the default `iOS emoji`.
- Font coverage checked with HarfBuzz: 3,944 of 3,963 Unicode 18.0 emoji have an iOS glyph. The 19 newest
  Emoji 17/18 entries use the phone font (or are hidden when the phone font cannot draw them).
- The font has one 109 px colour bitmap strike (CBDT/CBLC), the same format as Android's NotoColorEmoji.
- Viewed on the phone (Redmi 2312DRA50I, HyperOS, Android 16) on 2026-12-28: with Emoji style set to
  `iOS emoji`, the picker shows the iOS 26.4 emoji and a tap inserts the real Unicode emoji.
- The phone had `System emoji` selected from the earlier build, so it kept showing Android emoji after the
  update until the style was switched to `iOS emoji`. Skin-tone hold was not checked on the phone.
- Note: the font contains Apple emoji artwork. Publishing the app with it needs Apple's permission.

## iOS emoji in the NOVA test field (2026-12-28)

- `AppTextField` takes an optional `fontFamily`. The "Try the keyboard" field on the NOVA home screen uses the
  bundled iOS emoji font when Emoji style is `iOS emoji`, so inserted emoji look iOS inside NOVA too. Letters
  and other characters use the phone font. Verified on the phone: `😭qw` showed the iOS emoji and normal letters.
- The phone kept `System emoji` from the earlier build; after switching to `iOS emoji` the picker and the test
  field show iOS 26.4 emoji.
- Other apps (WhatsApp, Instagram and so on) draw their own text fields with the phone's emoji font. NOVA cannot
  change that. The ZIP pack is a Magisk module that replaces the whole system emoji font, but it needs a rooted
  phone. This phone has no `su`, so the module could not be installed.

## Themes and hold-to-speak mic effect (2026-12-28)

- New keyboard themes in `KeyboardTheme`: `TYPEWRITER`, `FROSTED_GLASS`, `LIQUID_GLASS` (`designsystem/.../NovaTheme.kt`).
- Typewriter: aged paper background with faint ruled lines, paper keys with ink borders and a small shadow, dark ink
  monospaced bold letters, `SPACE` label, maroon/brown accent, and a mechanical typewriter click on every key tap.
  The click is a generated 85 ms WAV (`keyboard/src/main/res/raw/typewriter_key.wav`) played with SoundPool
  (usage `ASSISTANCE_SONIFICATION`, so it follows the phone's system sound volume). It plays only in the Typewriter
  theme; other themes use the existing system click when `Key sound` is on.
- Frosted Glass: light pastel app chrome, soft blue/lavender/pink/mint blobs behind milky translucent keys with white
  edges and dark text.
- Liquid Glass: dark background with a slowly moving multi-colour fluid made of soft colour blobs; glossy translucent
  keys; accent colours follow the chosen fluid set. New setting `KeyboardSettings.fluidColor` (`FluidColor`:
  AURORA, OCEAN, SUNSET, CANDY), stored in DataStore as `fluid_color`. Fluid colour chips appear in the Theme card
  only when Liquid Glass is selected.
- `LocalKeyboardTheme` tells keyboard components which theme is active. `NovaPalettes.of` now takes `fluidColor`.
- The settings preview, toolbar gradients and the Enter key gradient also follow the new themes. The whole app chrome
  follows the selected palette (Typewriter and Frosted Glass make the app light paper / light frosted).
- Hold-to-speak: while `holdToSpeakActive` is true, the toolbar mic button switches to a spinning aurora sweep disc,
  two expanding wave rings, a small wavy sound line under the mic, and the mic icon bobs and sways slightly.
- Phone check (Redmi 2312DRA50I, Android 16): Typewriter keyboard viewed with typed text `qwe`, Typewriter sound
  playback seen in logcat (NOVA AudioTrack active for about 90 ms per tap), Frosted Glass keyboard viewed with typed
  text. Hold-to-speak aurora disc viewed in two screenshots 0.4 s apart; the colours and rotation changed between them.
  Liquid Glass and the four fluid colour sets were not viewed on the phone (the phone was in use), so only the build
  is checked for them. Screenshot views used Tall height, 22 dp corner radius and tall pill keys from earlier tests.

## Build commands

```
gradle testDebugUnitTest :app:assembleDebug
```

Result: BUILD SUCCESSFUL. 59 unit tests, 0 failures, 0 errors.
APK: `app/build/outputs/apk/debug/app-debug.apk`.
```
