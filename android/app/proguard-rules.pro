# Capacitor & Android WebView ProGuard / R8 rules for Play Store release builds
-keep class com.getcapacitor.** { *; }
-keep class com.arcade.pingpong.** { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
