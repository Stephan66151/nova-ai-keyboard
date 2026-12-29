<div align="center">

<img src="store/icon-512.png" alt="NOVA AI Keyboard" width="140" />

# NOVA AI Keyboard

**A private, fast Android keyboard with 21 AI tools, translation into 40 languages, Tanglish &amp; Tamil translation, 8 themes, voice typing and the iOS emoji picker.**

[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3ddc84?logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7f52ff?logo=kotlin&logoColor=white)](#tech-stack)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285f4?logo=jetpackcompose&logoColor=white)](#tech-stack)
[![AI](https://img.shields.io/badge/AI-Gemini%20%7C%20OpenAI-8b5cf6)](#ai-setup)
[![Privacy](https://img.shields.io/badge/privacy-no%20ads%20%C2%B7%20no%20tracking-22d3ee)](docs/privacy-policy.html)
[![License](https://img.shields.io/badge/license-MIT-facc15)](LICENSE)

[Website](https://nova-ai-keyboard-m3kmv9.freebuff.site) · [Download APK](https://github.com/Stephan66151/nova-ai-keyboard/releases/latest) · [Gemini API key guide](#ai-setup) · [Privacy policy](docs/privacy-policy.html)

</div>

---

## Why NOVA

Most keyboards send what you type to a server. NOVA does not. It is an offline-first Android keyboard with a built-in AI writing studio. You bring your own Google Gemini or OpenAI key, so you control the model, the cost and the data.

- **No account. No ads. No analytics. No NOVA server.**
- **Your key is encrypted** with the Android Keystore and stays on your phone.
- **Nothing is sent automatically.** AI runs only when you tap a tool.
- **Password fields are protected.** AI, voice and suggestions turn off.

## Features

### Keyboard engine
- Clean dark QWERTY layout with a 1–0 number row, Shift, Caps Lock and hold-to-delete backspace.
- Numbers and symbols layouts (`?123`, `=\<`).
- Selection-aware editing and precision cursor keys.
- Offline word suggestions from a built-in English word list.
- Search / Go action key in search fields, return arrow everywhere else.
- Emoji key and globe keyboard switcher.

### AI writing tools (21 tools and tones)
- Grammar, Spelling, Rewrite, Paraphrase, Summarize, Expand, Shorten and AI Reply.
- 8 message tones: Professional, Friendly, Casual, Formal, Confident, Polite, Simple, Natural.
- 5 translation tools: Tanglish → English, Tamil → English, English → Tamil, Mixed → English, and **Translate to any language**.
- **40 languages** for translation and NOVA Live Voice: English, Tamil, Hindi, Telugu, Malayalam, Kannada, Bengali, Marathi, Gujarati, Punjabi, Odia, Urdu, Nepali, Sinhala, Arabic, Japanese, Korean, Chinese, Thai, Vietnamese, Indonesian, Malay, Filipino, Turkish, French, Spanish, German, Italian, Portuguese, Dutch, Russian, Ukrainian, Polish, Czech, Romanian, Greek, Hebrew, Persian, Swedish and Swahili.
- Pick the target language in **Translate → Translate to any language**, then tap **Translate to &lt;language&gt;**.
- Every result is a preview. You choose **Insert** or **Reject**.
- Works with Google Gemini, OpenAI and any OpenAI-compatible provider.
- Automatic provider detection for `AIza…`, `AQ.…` and `sk-…` keys, with a one-tap connection test.

### Emoji
- iOS 26.4 emoji style (bundled font) or system emoji.
- 9 categories, instant search, recents, frequent emoji, favourites and skin tones.
- Covers 3,963 Unicode 18.0 emoji; the 19 newest entries use the phone font.

### Voice
- Hold-to-speak mic with a spinning aurora disc, wave rings and a live sound line.
- NOVA Live Voice translates speech into any of 40 languages and types it for you.
- Partial results and clear error messages.

### Themes and feel
- 8 themes: NOVA Dark, Pure Black, Midnight Purple, Ocean Blue, Minimal Grey, Typewriter, Frosted Glass, Liquid Glass.
- Typewriter plays a real mechanical key click (`SoundPool`, 85 ms WAV).
- Liquid Glass has four moving fluid colour sets: Aurora, Ocean, Sunset, Candy.
- Custom accent colour, key height (Compact / Standard / Tall), corner radius, key opacity, haptic strength and key sound.
- Live preview in the settings screen.

### More
- Clipboard panel that reads the clipboard only when you open it.
- Room AI history, deletable any time.
- DataStore settings.
- English and Tamil friendly.

## Screenshots

| Keyboard | Themes | AI preview |
| --- | --- | --- |
| _Add a phone screenshot here_ | _Add a phone screenshot here_ | _Add a phone screenshot here_ |

> Capture screenshots on a phone with `adb exec-out screencap -p > docs/screenshots/keyboard.png`, then update this table.

## Requirements

- Android 8.0 (API 26) or newer.
- Internet only for AI tools and translation.
- A Google Gemini or OpenAI API key for AI features.

## Install

1. Download the signed APK from [Releases](https://github.com/Stephan66151/nova-ai-keyboard/releases/latest).
2. Open the file on your phone and allow "Install unknown apps" if Android asks.
3. Open **NOVA AI Keyboard** → **Enable keyboard** → choose NOVA.
4. In any text field, tap the globe key and pick **NOVA AI Keyboard**.
5. Open **AI Settings** and add your key.

Full steps: [docs/INSTALL_GUIDE.md](docs/INSTALL_GUIDE.md).

## AI setup

### Google Gemini (free tier)
1. Open <https://aistudio.google.com/apikey>.
2. Sign in with your Google account.
3. Tap **Create API key** and pick or create a project.
4. Copy the key. It usually starts with `AIza` or `AQ.`.
5. In NOVA: **AI Settings → Google Gemini**, paste the key and tap **Test connection**.

The default model is `gemini-3.5-flash-lite`. The free tier has daily limits.

### OpenAI
1. Create a key at <https://platform.openai.com/api-keys>.
2. In NOVA: **AI Settings → OpenAI**, paste the key and tap **Test connection**.

OpenAI is paid and billed by OpenAI. Any OpenAI-compatible endpoint also works.

> Tutorial video: [How to get a Gemini API key](docs/tutorial/nova-gemini-api-key-tutorial.mp4) (also on the website, with subtitles in 26 languages).
>
> UGC short ad: [NOVA AI Keyboard in 52 seconds](docs/ugc/nova-ugc-ad.mp4) (vertical 9:16, real NOVA layout, English voiceover, song mix that follows the voiceover).

## Website

The website is a static site hosted on Cloudflare (always online, does not need a laptop).

- **URL:** <https://nova-ai-keyboard-m3kmv9.freebuff.site>
- **Language gate:** visitors pick one of 26 languages before entering. The page text and the tutorial video subtitles switch to that language.
- **Videos:** the Gemini API key tutorial (with 26 subtitle tracks) and the 52-second UGC ad load only when you press play.
- **Lightweight:** no backdrop blur filters, no moving background blobs, no cursor tracking. Animations pause off screen.
- Source: `website/public/`. Rebuild the language files and subtitles with `python scripts/make_site_i18n.py`.

## Build

Requirements: JDK 17, Android SDK 35.

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:assembleRelease        # signed release APK
./gradlew :app:bundleRelease          # signed AAB for Google Play
./gradlew testDebugUnitTest           # 79 unit tests
```

Release signing reads `signing/keystore.properties` (not in this repository). Create your own keystore for a fork:

```bash
keytool -genkeypair -v -keystore signing/nova-release.jks -alias nova \
  -keyalg RSA -keysize 2048 -validity 10000
```

Create `signing/keystore.properties`:

```properties
storeFile=nova-release.jks
storePassword=...
keyAlias=nova
keyPassword=...
```

### iOS emoji font

The iOS 26.4 emoji font is **not** included in this repository. Apple owns that artwork, and it cannot be redistributed. To build the iOS emoji style in a fork, add a licensed colour emoji font at:

```
emoji/src/main/assets/fonts/ios_emoji.ttf
```

Without it, use the system emoji style. Do not publish an app with Apple's emoji artwork without Apple's permission.

## Project structure

```
app/           App shell, screens, view models, Hilt DI
keyboard/      IME service, keyboard engine, layouts, suggestions, clipboard
ai/            AI providers (Gemini, OpenAI), prompts, Tanglish/Tamil and 40-language translation
emoji/         Emoji catalog, picker, categories, search, iOS font loading
voice/         Speech recognition
translation/   Tanglish / Tamil translation data
designsystem/  Theme, palettes, components
docs/          Privacy policy, install guide, Play release notes
website/       Marketing website (static, deployed on Cloudflare)
store/         Play Store graphics (512 icon, 1024×500 feature graphic)
docs/tutorial/ Gemini API key tutorial video
docs/ugc/      UGC short ad video
```

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Hilt · Room · DataStore · Retrofit + OkHttp · Kotlinx Serialization · Android Keystore · SoundPool · Gradle version catalogs.

## Privacy

Read the full [privacy policy](docs/privacy-policy.html). Short version: typed text stays on your device. AI text goes only to the provider you chose, only when you start an AI tool.

## Contributing

Issues and pull requests are welcome. Please keep the privacy rules: no analytics, no ads, no hidden network calls.

## License

Code: [MIT](LICENSE). Brand name, icon and store art: © 2026 Stephan66151, all rights reserved. Third-party names (Gemini, OpenAI, Apple) belong to their owners. This project is not affiliated with Google, OpenAI or Apple.
