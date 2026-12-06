# Keep Room entities, DAOs & generated database classes intact under R8
-keep class com.fahm.qudrat.data.local.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# OkHttp & Kotlin Coroutines rules for minified release APK
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keepclassmembers class * {
    @androidx.annotation.Keep <methods>;
}
