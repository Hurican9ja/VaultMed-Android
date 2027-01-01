# Keep kotlinx.serialization generated serializers & annotations
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.vaultmed.android.data.**$$serializer { *; }
-keepclassmembers class app.vaultmed.android.data.** {
    *** Companion;
}
-keepclasseswithmembers class app.vaultmed.android.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class app.vaultmed.android.data.** { *; }

# Keep Supabase-kt & Ktor client internals safe under R8 full mode
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.github.jan.supabase.**
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn javax.naming.**
-dontwarn java.lang.management.**
-dontwarn kotlin.reflect.**
-dontwarn com.google.errorprone.annotations.**

# Keep ML Kit OCR & Document Scanner classes safe under R8
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**

# Keep WorkManager, Room, and App Startup constructors safe under R8 full mode
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { <init>(); }
-keep class androidx.work.** { *; }
-keep class androidx.startup.** { *; }
-keep class app.vaultmed.android.data.UploadWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }

# Keep AndroidX BiometricPrompt callbacks & classes safe under R8
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**
