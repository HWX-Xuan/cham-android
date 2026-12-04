# kotlinx.serialization keeps its generated serializers through the plugin.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class io.github.hwx_xuan.cham.**$$serializer { *; }
-keepclassmembers class io.github.hwx_xuan.cham.** { *** Companion; }

# Shizuku is reached through reflection (Shizuku.newProcess) and a content
# provider declared in the manifest; R8 must not rename or strip it.
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Root fallback uses libsu, which relies on reflection for its shell classes.
-keep class com.topjohnwu.superuser.** { *; }
-dontwarn com.topjohnwu.superuser.**
