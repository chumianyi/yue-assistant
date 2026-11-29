# YUE助理 混淆规则
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclasseswithmembernames class * { native <methods>; }
-keepclassmembers class * { void *(android.view.View); }
-keep class com.yue.assistant.** { *; }
-keep class com.chaquo.python.** { *; }
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.app.Activity
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep class * implements android.os.Parcelable { public static final ** CREATOR; }
-keep class com.google.gson.** { *; }
-dontwarn okhttp3.**
-dontwarn kotlin.**
