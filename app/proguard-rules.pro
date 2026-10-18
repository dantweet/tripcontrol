-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

-keep,includedescriptorclasses class com.dantweet.loungeflightcontrol.**$$serializer { *; }
-keepclassmembers class com.dantweet.loungeflightcontrol.** {
    *** Companion;
}
-keepclasseswithmembers class com.dantweet.loungeflightcontrol.** {
    kotlinx.serialization.KSerializer serializer(...);
}
