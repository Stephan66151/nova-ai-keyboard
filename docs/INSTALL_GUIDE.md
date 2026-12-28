# NOVA AI Keyboard - Install Guide

Version: 1.0.0-alpha6

## Files

- `NOVA-AI-Keyboard-release.apk` - signed release APK. Install this on your phone.
- `NOVA-AI-Keyboard-release.aab` - signed Android App Bundle. Upload this to Google Play.
- `NOVA-AI-Keyboard-debug.apk` - debug build for testing.

Both release files are in `C:\Users\user\Downloads\`.

## Install the release APK on your phone

1. Copy `NOVA-AI-Keyboard-release.apk` to your phone (USB cable, Google Drive or chat app).
2. Open the file on the phone.
3. If Android asks, allow "Install unknown apps" for the app you used to open the file.
4. Tap **Install**. If an older NOVA build is installed with a different key, uninstall it first, then install again.
5. Open **NOVA AI Keyboard** app.
6. Tap **Enable keyboard** and choose **NOVA AI Keyboard** in the list.
7. Go back to the app and tap **Switch keyboard** (or open any text field and pick NOVA from the keyboard switcher).
8. Add your AI key in **AI Settings** and tap **Test connection**.

## Notes

- The release APK and debug APK use different signing keys. Uninstall the debug version before you install the release version.
- The release APK is signed with the key in `signing/nova-release.jks`. Keep `signing/` safe and private. You need the same key for every future update. If you lose it, you cannot update the Play Store app.
- The `.aab` file is for Google Play upload only. Android phones cannot install an `.aab` directly.
- Internet is needed only for AI tools (grammar, translate, rewrite, reply, tone). Typing, emoji, clipboard, themes and word suggestions work offline.
- AI key is stored encrypted on the phone with Android Keystore. Never share it in chat or files.

## Build again

```bash
gradle :app:assembleRelease :app:bundleRelease
```

Outputs:

- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`
