# Silicon Send

**Send any file from one phone to another — no account, no size limit, encrypted end-to-end.**
A Silicon Dreams app.

- **Same Wi-Fi:** the two phones connect directly (like ShareIt). Scan a QR code. Works with **no internet at all.**
- **Different places:** share a **6-digit code** to connect over the internet through a small relay you host.
- **No sign-up, no phone number, no ads.**
- **End-to-end encryption** on every transfer: a fresh ECDH key agreement per transfer, then AES-256-GCM. On internet transfers the relay only ever sees ciphertext.
- **Any file, any size** — files are streamed in chunks, so multi-gigabyte files never load into memory.

## Build the APK (Android Studio)

1. Install **Android Studio** (Hedgehog or newer).
2. **File → Open** and choose this `SiliconSend` folder. Let Gradle sync (it downloads the Android SDK bits automatically — those are the servers that were blocked in the cloud machine this project was authored on, which is why it ships as a project rather than a prebuilt APK).
3. Plug in a phone (USB debugging on) and press **Run ▶**, or **Build → Build Bundle(s) / APK(s) → Build APK(s)** to get an installable `app-debug.apk`.
4. For a shareable release build: **Build → Generate Signed Bundle / APK → APK**, create a keystore, and build the **release** variant (this one is obfuscated with R8). See `SECURITY.md`.

The Gradle **wrapper is included**, so you don't need Gradle installed — Android Studio uses it.

## Over-the-internet transfers: host the relay

Internet transfers need a small relay server (same-Wi-Fi transfers do not). It's in [`/relay`](relay) — a ~60-line Node server that pairs two phones and forwards their (already-encrypted) bytes. Host it on any cheap VPS, put HTTPS in front, and set its address in the app (**menu → Relay server…**) or in `app/build.gradle.kts` (`DEFAULT_RELAY_URL`). The default is a placeholder (`wss://relay.example.com`) and must be changed before internet transfers work.

## What was tested, and what wasn't

This project was authored in a cloud sandbox **without the Android SDK**, so the Android app itself was **not compiled here** — open it in Android Studio, which may surface small fixes. What **was** verified, by independent simulation on this machine:

- The **encryption + transfer protocol** was run end-to-end: two simulated phones transferred a real 12 MB file through the relay with a byte-perfect, SHA-256-verified result, and the relay saw only ciphertext.
- The exact **Java/JCE crypto** that ships in `Crypto.kt` was cross-checked against the reference and produces an **identical** ECDH secret, HKDF key and AES-GCM ciphertext — so two phones interoperate exactly.

## Project layout

```
app/                     the Android app (Kotlin + Jetpack Compose)
  src/main/java/.../core  crypto, transports (LAN + relay), transfer engine, file/QR utils
  src/main/java/.../ui    animated logo, theme, screens
relay/                   the Node relay server (Docker + plain node)
branding/                logo master SVG and rendered icons
SECURITY.md              the honest security & anti-tamper notes
```

## A note on "nobody can copy or reverse-engineer it"

That is not possible for any app, and this one doesn't pretend otherwise. What it does include — R8 obfuscation and a signing-certificate check that blocks re-signed clones — raises the cost of copying and tampering a lot, but a determined attacker can still decompile an APK. See `SECURITY.md` for exactly what each measure does and doesn't do.

## Marketing assets (included)

- `web/` — the **download web page** (`index.html` + `terms.html`). Host this folder; drop the built APK next to it as `silicon-send.apk`. It already embeds the tutorial video and a scan-to-open QR.
- `media/video/out/promo.mp4` — a **15-second promotional video** (vertical 9:16), ready to post as a **WhatsApp status**.
- `media/video/out/tutorial.mp4` — a **30-second tutorial** walking through a full transfer.
- `branding/logo_master.svg` + `branding/logo_512.png` — the logo; `branding/play_store_icon_512.png` for store listings.
- The videos are regenerable: `cd media/video && python3 capture.py`.
