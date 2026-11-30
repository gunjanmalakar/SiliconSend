# How to get the Silicon Send APK

This cloud project doesn't include a prebuilt `.apk` because an APK must be compiled with the
Android SDK (Google's build tools). Pick whichever path suits you — all three give you the same app.

## Option A — No installs: build on GitHub (recommended if you don't use Android Studio)
1. Put this project in a GitHub repo (github.com → New repository → upload the files, or `git push`).
2. GitHub automatically runs the included workflow (`.github/workflows/build-apk.yml`). You can also
   open the **Actions** tab → **Build APK** → **Run workflow**.
3. When it finishes (about 3–5 minutes), open that run and download the **silicon-send-apk** artifact.
   Inside is **app-debug.apk** — install it on any Android 7.0+ phone.
   (On the phone, allow “Install unknown apps” for your browser/Files app when asked.)

## Option B — Android Studio (fastest if you have it)
1. **File → Open** this folder, let Gradle sync.
2. **Build → Build Bundle(s)/APK(s) → Build APK(s)** → click **locate** → that's your installable APK.

## Option C — Command line (if you have the Android SDK)
```
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

## Notes
- The **debug** APK is already signed with Android's debug key, so it installs directly — no keystore needed.
- For a Play Store / shareable **release** build (obfuscated), use **Build → Generate Signed Bundle / APK**
  and see `SECURITY.md`.
- Before internet transfers work, set your relay URL in `app/build.gradle.kts` (same-Wi-Fi needs no setup).
