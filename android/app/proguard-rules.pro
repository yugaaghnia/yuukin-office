# YuukinOffice Release ProGuard / R8 Rules
# Preserve all JNI-bound packages and native methods to prevent runtime UnsatisfiedLinkError.

-keep class org.libreoffice.** { *; }
-keep interface org.libreoffice.** { *; }
-keep class com.collabora.** { *; }
-keep interface com.collabora.** { *; }

# Keep all native methods and their classes
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Keep AndroidX & R8 @Keep annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep WebView JavaScript bridge methods (COOLMessageHandler)
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep custom Views inflated from XML layouts
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Suppress non-critical warnings from third-party libraries
-dontwarn com.android.tools.r8.**
