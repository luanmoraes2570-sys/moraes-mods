-keep class top.niunaijun.** { *; }
-keep class black.** { *; }
-keep class me.weishu.** { *; }
-keep class org.lsposed.** { *; }
-keep interface ** extends android.os.IInterface { *; }
-keepclassmembers class * extends android.os.Binder { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.moraes.mods.App { *; }
-keep class com.moraes.mods.NativeSec { *; }

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

-dontwarn **
-allowaccessmodification
-renamesourcefileattribute ""
-obfuscationdictionary dict.txt
-classobfuscationdictionary dict.txt
-packageobfuscationdictionary dict.txt

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
}
