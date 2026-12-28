# NOVA AI Keyboard - Google Play release notes

Release build prepared on 2026-12-27.

- Version name: `1.0.0`
- Version code: `7`
- Package: `com.nova.aikeyboard`
- Signed AAB: `C:\Users\user\Downloads\NOVA-AI-Keyboard-release-1.0.0.aab`
- Signed APK: `C:\Users\user\Downloads\NOVA-AI-Keyboard-release-1.0.0.apk`
- Signing key: `signing/nova-release.jks` (cert SHA-256 `855b8dde...2bb58`)

## Store listing text

**App name (30 chars max):** NOVA AI Keyboard

**Short description (80 chars max):**
Smart keyboard with AI tools, Tanglish and Tamil translation, and an emoji picker.

**Full description:**
NOVA AI Keyboard is a private, fast keyboard for Android with built-in AI writing tools.

Keyboard
- Clean dark QWERTY layout with a number row, shift, caps lock and hold-to-delete backspace.
- Numbers and symbols layouts.
- Word suggestions from a built-in offline word list.

AI tools
- Grammar, spelling, rewrite, paraphrase, summarize, expand, shorten and AI reply.
- 8 message tones.
- Tanglish to English, Tamil to English, English to Tamil and mixed to English.
- Works with Google Gemini, OpenAI or any OpenAI-compatible provider. You add your own API key.
- Every AI result is shown as a preview. You choose Insert or Reject.

Emoji
- Emoji picker in iOS 26.4 emoji style or system emoji style, with categories, search, recents, frequent emoji, favorites and skin tones.
- Includes the newest emoji up to Unicode 18.0 (19 newest ones use the phone font).

More
- Voice typing with Android speech recognition (English India, English US, Tamil India).
- Clipboard panel that reads the clipboard only when you open it.
- 8 themes: NOVA Dark, Pure Black, Midnight Purple, Ocean Blue, Minimal Grey, Typewriter (with mechanical typewriter key click), Frosted Glass and Liquid Glass (moving fluid background with Aurora, Ocean, Sunset and Candy colour sets).
- Custom accent color, key height, key corner radius, haptics and key sound.

Privacy
- No account. No ads. No analytics.
- Typed text is never sent automatically. AI tools run only when you tap one.
- Password fields block AI tools, voice typing and suggestions.
- API key is encrypted with Android Keystore. AI history can be deleted any time.

## Play Console steps

1. Open https://play.google.com/console and sign in with your Google account.
2. Pay the one-time 25 USD developer fee and complete identity verification, if not done already.
3. Create app: name "NOVA AI Keyboard", default language English, app (free), category "Tools".
4. App integrity: upload `NOVA-AI-Keyboard-release-1.0.0.aab` to a release. Enroll in Play App Signing. Use version code 7 for the first release.
5. Store presence > Store listing: add the text above, app icon (512x512 PNG), feature graphic (1024x500 PNG) and at least 2 phone screenshots. Capture them on a phone.
6. Policy > App content: fill the forms. Key answers for this build:
   - Privacy policy URL: public URL of `docs/privacy-policy.html` (host it, for example on GitHub Pages).
   - Ads: No. App access: all features work without login; AI tools need the user's own API key (say this in the notes).
   - Data safety: data is not collected by the developer. Text is sent to the AI provider the user chose only when the user starts an AI tool. Data is encrypted in transit. Users can delete AI history and API key. No data is shared by the developer.
   - Content rating: complete the questionnaire; no mature content expected.
   - Targets: target audience 13+ or 18+ (not children).
7. Testing > Closed testing: personal developer accounts made after Nov 2023 need 12 testers for 14 continuous days before production access. Add 12 testers, release to closed testing, wait 14 days.
8. Production > Create release: add the same AAB, write release notes, send for review.

## Fix before upload

- Replace `support@example.com` in `docs/privacy-policy.html` with your real email and host the page at a public URL.
- Install the APK on a phone and test typing, delete hold, numbers layout, emoji panel and AI before you submit.
- Check the package name `com.nova.aikeyboard` is still free on Play Console before you upload.
