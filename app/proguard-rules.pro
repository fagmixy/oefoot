# OELive Release ProGuard / R8 Rules
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keepattributes SourceFile,LineNumberTable

# Keep Moshi generated adapters & JSON models
-keepclassmembers class com.example.data.model.** { *; }
-keep class com.example.data.model.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter { public <init>(...); }

# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class com.example.data.local.** { *; }

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# DataStore protobuf lite
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
  <fields>;
}
