# R8 / ProGuard rules for CoShare release builds.
#
# Most libraries (Hilt, Room, Ktor, kotlinx.serialization, WorkManager, Credentials, Tink, Coil,
# Firebase, Compose) ship their own consumer rules, so this file only holds what the app itself needs.

# Keep readable stack traces in Play Console crash reports (the mapping file is uploaded with the bundle).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# kotlinx.serialization: annotations and generated serializers are looked up by name at runtime.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**

# Network DTOs are decoded from JSON by field name; never rename or strip them.
-keep class com.raindropstudio.coshare.data.remote.dto.** { *; }

# Navigation keys are written to saved state and read back as JSON (polymorphic sealed interface).
-keep class com.raindropstudio.coshare.core.navigation.** { *; }

# Enums are persisted by name (preferences, Room, wire values) and decoded with valueOf/entries.
-keepclassmembers enum com.raindropstudio.coshare.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Ktor logging pulls in an optional SLF4J binding that is not on Android.
-dontwarn org.slf4j.**
