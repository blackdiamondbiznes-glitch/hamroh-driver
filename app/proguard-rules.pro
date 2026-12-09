# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep kotlinx.serialization runtime and generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class uz.hamroh.app.data.model.**$$serializer { *; }
-keepclassmembers class uz.hamroh.app.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class uz.hamroh.app.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class uz.hamroh.app.model.**$$serializer { *; }
-keepclassmembers class uz.hamroh.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class uz.hamroh.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class uz.hamroh.app.data.local.**$$serializer { *; }
-keepclassmembers class uz.hamroh.app.data.local.** {
    *** Companion;
}
-keepclasseswithmembers class uz.hamroh.app.data.local.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Ktor / OkHttp / osmdroid classes referenced dynamically
-dontwarn io.ktor.**
-dontwarn kotlinx.atomicfu.**
-dontwarn okio.**
-dontwarn org.osmdroid.**
-keepclassmembers class * extends kotlinx.serialization.KSerializer { *; }

