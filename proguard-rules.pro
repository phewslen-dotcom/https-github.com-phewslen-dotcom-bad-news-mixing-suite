# ============================================================
# B.N.A. ARCHITECT STUDIO — proguard-rules.pro
# R8 / ProGuard keep rules v1.9 [SYMBIOSIS]
# ============================================================

# ── B.N.A. Package: keep all classes ─────────────────────
-keep class com.bna.architect.app.** { *; }

# ── Capacitor: keep plugin bridge intact ─────────────────
-keep class com.getcapacitor.** { *; }
-keep @com.getcapacitor.annotation.CapacitorPlugin class * { *; }
-keepclassmembers class * {
    @com.getcapacitor.PluginMethod *;
}

# ── AndroidX / Support Library ────────────────────────────
-keep class androidx.** { *; }
-dontwarn androidx.**

# ── OkHttp (Alpha Wave uploads) ───────────────────────────
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# ── Gson (ledger.json serialization) ──────────────────────
-keep class com.google.gson.** { *; }
-keepattributes Signature
-keepattributes *Annotation*
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# ── Nordic BLE (Symbiote Suit heart rate) ─────────────────
-keep class no.nordicsemi.android.ble.** { *; }

# ── NFC ───────────────────────────────────────────────────
-keep class android.nfc.** { *; }

# ── WebView / JavaScript Interface ────────────────────────
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# ── Audio (GhostBufferService) ────────────────────────────
-keep class android.media.AudioRecord { *; }
-keep class android.media.AudioFormat { *; }

# ── Enum values ───────────────────────────────────────────
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ── Remove all logging in release builds ──────────────────
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}