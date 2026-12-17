# The portal page calls this object by name from JavaScript, so R8 must not rename it and must
# keep the @JavascriptInterface method reachable.
-keep class com.stardust.modernmywe.portal.PortalBridge { public *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

# AndroidX biometric and fragment talk to the activity through reflection on some API levels.
-keep class androidx.biometric.** { *; }
-keep class androidx.fragment.app.FragmentActivity { *; }
-dontwarn androidx.biometric.**

# Kotlin metadata is used by reflection-free libraries only; keep it for readable crash reports.
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*
