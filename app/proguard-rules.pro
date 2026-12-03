# SoundScene ProGuard / R8 rules

-keepattributes *Annotation*
-keepattributes Signature

# Kotlinx Serialization
-keepattributes InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.soundscene.app.data.remote.dto.**$$serializer { *; }
-keepclassmembers class com.soundscene.app.data.remote.dto.** {
    *** Companion;
}
-keepclasseswithmembers class com.soundscene.app.data.remote.dto.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit
-keepattributes Exceptions
-dontwarn okio.**
-dontwarn javax.annotation.**

# ShazamKit (when AAR is added)
-keep class com.shazam.shazamkit.** { *; }
-dontwarn com.shazam.shazamkit.**
