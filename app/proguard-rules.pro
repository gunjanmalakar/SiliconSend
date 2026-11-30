# Silicon Send — R8 / ProGuard rules.
# Goal: aggressive obfuscation of our own code while keeping the libraries working.
# NOTE: obfuscation makes reverse-engineering and cloning much harder, not impossible.

# --- Aggressive obfuscation of our own code ---
-allowaccessmodification
-repackageclasses 'o'
-overloadaggressively
-optimizationpasses 5

# Keep crash-line info usable but mapped (keep the mapping file private!)
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# --- OkHttp ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- ZXing (QR) ---
-dontwarn com.google.zxing.**
-keep class com.journeyapps.barcodescanner.** { *; }
-keep class com.google.zxing.** { *; }

# --- Kotlin coroutines ---
-dontwarn kotlinx.coroutines.**

# Keep the Application/Activity entry points (the manifest references them).
-keep public class com.silicondreams.send.MainActivity

# Everything else in com.silicondreams.send.** may be freely renamed/shrunk by R8.
