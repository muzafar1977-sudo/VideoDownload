# Keep youtubedl-android & FFmpeg wrappers and JSON mapper classes
-keep class com.yausername.youtubedl_android.** { *; }
-keep class com.yausername.ffmpeg.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Jackson annotations & getter/setter reflection used by VideoInfo / VideoFormat
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable
-keepclassmembers class com.yausername.youtubedl_android.mapper.** { *; }

# Keep OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Keep Room entities & DAOs
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep Compose / Android Entry Points
-keep class com.example.VideoDownloadApp { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.service.DownloadForegroundService { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**
