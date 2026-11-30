# Security & anti-tamper — the honest version

This file explains plainly what Silicon Send protects, what it doesn't, and what the "make it uncopyable" measures really achieve. No marketing.

## 1. Encryption (this part is strong)

Every transfer:

1. Both phones generate a **fresh ephemeral P-256 (secp256r1) key pair** — new every transfer.
2. They exchange public keys and compute a shared secret with **ECDH**.
3. **HKDF-SHA256** turns that into a 256-bit key.
4. Every frame (header + each file chunk) is encrypted with **AES-256-GCM**, which also authenticates it — if a single byte is altered in transit, decryption fails and the transfer is rejected.
5. The receiver verifies a **SHA-256** of the whole file at the end.

On **internet** transfers the relay only forwards bytes; it never has the key, so it sees **ciphertext only**. On **same-Wi-Fi** transfers there is no server at all.

**What this does not do:** it does not verify *who* the other phone is by itself. Anyone who has the QR code or the 6-digit code can be the other end. Treat the code like a one-time password: show the QR directly, or read the 6-digit code to the person you mean to send to. The encryption protects the data in transit; it can't know your intent.

## 2. Making the app hard to copy / reverse-engineer

> **The honest headline: you cannot make an Android APK impossible to copy or reverse-engineer. Anyone can copy an APK file, and a determined person can decompile it. These measures raise the cost and stop casual copying and resigned "mod" builds — nothing makes it impossible.**

What's included:

- **R8 code shrinking + obfuscation** (release build). Class, method and field names are stripped and renamed, unused code is removed, and the control flow is optimized. Decompiled output becomes hard to read. Turned on in `app/build.gradle.kts` (`isMinifyEnabled = true`) with aggressive rules in `app/proguard-rules.pro`.
- **Resource shrinking** removes unused resources.
- **A signing-certificate check** (`SignatureGuard.kt`). To redistribute a modified copy, a cloner must re-sign the APK with *their own* key. If you paste your release certificate's SHA-256 into `RELEASE_CERT_SHA256` (below), the app refuses to run when the signature doesn't match — so a re-signed clone won't start for users.

What would make it stronger (optional, not included to keep the build simple and dependency-light):

- **Play App Signing + Play Integrity API** — Google verifies the install is genuine and from Play. This is the realistic "anti-clone" answer for a real release.
- **Native (NDK/C++) packing** of the most sensitive logic, and a commercial obfuscator/string-encryptor.

None of these, alone or together, make the app uncopyable. They make it not worth the effort for almost everyone.

## 3. Turning on the signature check

1. Build a **signed release** once and note your keystore.
2. Get the certificate SHA-256:
   `keytool -list -v -keystore your.keystore -alias your_alias` → copy the **SHA-256** line.
3. Paste it into `app/build.gradle.kts`:
   `buildConfigField("String", "RELEASE_CERT_SHA256", "\"AB:CD:...\"")` (colons are fine).
4. Rebuild the release. Now a re-signed clone won't run.

Leave it blank during development (the check is skipped when blank).

## 4. Other hardening already set

- `android:allowBackup="false"` and backup-exclusion rules — the app's data isn't swept into cloud backups.
- `debuggable` is off in release (AGP default).
- No analytics, no third-party trackers, no accounts, nothing stored on any server.

## 5. Keep your mapping file

When you build a release, R8 writes `app/build/outputs/mapping/release/mapping.txt`. **Keep it private** and save it — it's what lets *you* de-obfuscate a crash report, and you don't want to hand it out.
