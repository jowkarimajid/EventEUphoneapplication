# kotlinx.serialization: keep generated serializers of the API models.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class online.eventeu.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class online.eventeu.app.**$$serializer { *; }

# MapLibre uses JNI.
-keep class org.maplibre.android.** { *; }
-dontwarn org.maplibre.android.**
