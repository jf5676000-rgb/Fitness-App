# PulseFit R8 configuration.

# kotlinx.serialization: keep @Serializable generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.pulsefit.**$$serializer { *; }
-keepclassmembers class io.pulsefit.** { *** Companion; }
-keepclasseswithmembers class io.pulsefit.** { kotlinx.serialization.KSerializer serializer(...); }

# Room generated implementations.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Hilt / Dagger
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# MapLibre uses reflection for GeoJSON deserialisation.
-keep class org.maplibre.geojson.** { *; }
-dontwarn org.maplibre.**

# Health Connect is optional at runtime: the app degrades gracefully.
-dontwarn androidx.health.connect.client.**

# Ktor / OkHttp
-dontwarn org.slf4j.**
-dontwarn kotlinx.coroutines.debug.**

# Keep line numbers for readable crash reports (crash reports never include health data).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
