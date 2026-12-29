# Vault 365 ProGuard / R8 Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Keep Room entities & DAOs
-keep class com.vault365.app.data.local.** { *; }

# Keep kotlinx.serialization backup models
-keepclassmembers class com.vault365.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.vault365.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.vault365.app.data.backup.** { *; }
