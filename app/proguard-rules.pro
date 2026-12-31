# Keep line numbers for crash diagnostics without leaking local paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# GanadoPro data models (used by Firestore, Room, Moshi, and JSON serialization)
-keep class com.example.model.** { *; }
-keep class com.example.drive.** { *; }
-keep class com.example.calendar.** { *; }
-keep class com.example.update.AppUpdateInfo { *; }

# Moshi / Retrofit / OkHttp
-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
    @com.squareup.moshi.FromJson <methods>;
    @com.squareup.moshi.ToJson <methods>;
}
-keepclassmembers class * implements com.squareup.moshi.JsonAdapter { *; }
-keepclassmembers,allowobfuscation,allowshrinking interface retrofit2.Call
-keepclassmembers,allowobfuscation,allowshrinking class retrofit2.Response
-keepclassmembers,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation

# Room
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.paging.**

# Firebase & Google Play Services / Credential Manager
-keepattributes *Annotation*
-keepclassmembers class com.google.firebase.** { *; }
-dontwarn com.google.android.gms.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
