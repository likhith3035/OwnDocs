# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.likhith.auradocs.**$$serializer { *; }
-keepclassmembers class com.likhith.auradocs.** {
    *** Companion;
}

# PDFBox-Android (suppress optional BouncyCastle/awt/jp2 warnings)
-dontwarn org.bouncycastle.**
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn com.gemalto.jp2.**
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }

# CameraX & Guava ListenableFuture
-dontwarn com.google.common.util.concurrent.**
-keep class androidx.camera.** { *; }

# Biometric & ML Kit thin Play Services wrappers
-keep class androidx.biometric.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.vision.documentscanner.** { *; }
-keep class com.google.mlkit.vision.text.** { *; }
