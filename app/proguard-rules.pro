-optimizationpasses 5
-dontskipnonpubliclibraryclasses
-verbose
-allowaccessmodification

-repackageclasses 'a.a.a'
-obfuscationdictionary dictionary.txt
-classobfuscationdictionary dictionary.txt
-packageobfuscationdictionary dictionary.txt

-keepattributes *Annotation*, InnerClasses, Signature, SourceFile, LineNumberTable

-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }
-keep class com.luksstore.clock.Integrity { *; }
-keep class com.luksstore.clock.CryptoUtils { *; }
-keep class com.luksstore.clock.StrObfuscator { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class nl.dionsegijn.konfetti.** { *; }
-keep class androidx.core.content.FileProvider { *; }

-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName <fields>;
    @com.google.firebase.firestore.DocumentId <fields>;
    @com.google.firebase.firestore.Exclude <methods>;
}

-keepclassmembers class **.R$* { public static <fields>; }

-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn rikka.shizuku.**
-dontwarn nl.dionsegijn.konfetti.**

-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
