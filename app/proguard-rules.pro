# Keep kotlinx serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.daingai.studio.**$$serializer { *; }
-keepclassmembers class com.daingai.studio.** { *** Companion; }
-keepclasseswithmembers class com.daingai.studio.** { kotlinx.serialization.KSerializer serializer(...); }
