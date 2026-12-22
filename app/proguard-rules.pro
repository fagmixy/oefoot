# OEFoot Release ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations
-keepattributes SourceFile,LineNumberTable

# Kotlin metadata & reflection (required for Moshi Kotlin adapters)
-keep class kotlin.Metadata { *; }

# Keep Networking (OkHttp & Okio)
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Moshi adapters, fixtures models, and GitHub Releases JSON DTOs
-keep class com.squareup.moshi.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { public <init>(...); }
-keepclassmembers class com.example.data.model.** { *; }
-keep class com.example.data.model.** { *; }
-keepclassmembers class com.example.data.update.** { *; }
-keep class com.example.data.update.** { *; }

# Keep Room database, entities, and DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class com.example.data.local.** { *; }

# Keep DataStore protobuf lite
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
  <fields>;
}

# Keep Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# Keep FileProvider (in-app OTA APK installer) and core entry points / Compose TV classes
-keep class androidx.core.content.FileProvider { *; }
-keep class com.example.MainActivity { *; }
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
  <init>(...);
}
-keepclassmembers class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# Keep Coil image loader & decoders
-keep class coil.** { *; }
-dontwarn coil.**

