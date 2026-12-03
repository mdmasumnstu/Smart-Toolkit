# Project specific R8/ProGuard rules for release size minimization.

-keepattributes *Annotation*

# Room Database & Data Models
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class com.example.data.model.** { *; }

# ML Kit Barcode Scanning & Text Recognition (consumer rules preserve native JNI callbacks)
-dontwarn com.google.mlkit.vision.barcode.**
-dontwarn com.google.mlkit.vision.text.**

# PdfBox-Android (preserve encryption handlers while allowing R8 to strip unused AWT/print modules)
-keep class com.tom_roush.pdfbox.pdmodel.encryption.** { *; }
-dontwarn com.tom_roush.pdfbox.**
-dontwarn org.bouncycastle.**

# ZXing QR and Barcode library (R8 strips unused decoders/readers)
-dontwarn com.google.zxing.**

# CameraX (consumer rules preserve required service providers)
-dontwarn androidx.camera.**

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
