-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class rikka.shizuku.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn rikka.shizuku.**

# Ofusca tudo (Nomes de variáveis e classes)
-repackageclasses 'com.luksstore.clock'
-allowaccessmodification
-optimizationpasses 5
-obfuscationdictionary dictionary.txt
-classobfuscationdictionary dictionary.txt

# Remove os logs (Ninguém vê o que o app faz)
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
