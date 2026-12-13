# Entry-point Android components instantiated by the OS
-keep class com.scankeys.app.ime.ScanKeysImeService { *; }
-keep class com.scankeys.app.MainActivity { *; }

# Keep Theme preferences, IME classes, and all enum values/valueOf under R8 shrinking
-keep class com.scankeys.app.ui.theme.** { *; }
-keep class com.scankeys.app.ime.** { *; }
-keepclassmembers enum com.scankeys.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room entities, DAOs, and KSP-generated database implementations
-keep class com.scankeys.app.data.** { *; }

# Bundled ML Kit Barcode Scanning
-keep class com.google.mlkit.** { *; }

# CameraX reflection providers and lifecycle-bound components
-keep class androidx.camera.** { *; }

# Pure offline ZXing QR encoder
-keep class com.google.zxing.** { *; }
