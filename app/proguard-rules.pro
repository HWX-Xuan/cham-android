# kotlinx.serialization keeps its generated serializers through the plugin.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class io.github.hwx_xuan.cham.**$$serializer { *; }
-keepclassmembers class io.github.hwx_xuan.cham.** { *** Companion; }
