# Serialization for the panel model.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

-keepclassmembers class dev.luna.easytouch.data.** {
    *** Companion;
}
-keepclasseswithmembers class dev.luna.easytouch.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
