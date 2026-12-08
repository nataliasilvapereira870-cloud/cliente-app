# --- REGRAS PARA NÃO QUEBRAR O APP ---
-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class rikka.shizuku.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn rikka.shizuku.**

# --- REGRAS PARA EMBARALHAR O CÓDIGO ---
-repackageclasses 'com.luksstore.clock'
-allowaccessmodification
-optimizationpasses 5
-obfuscationdictionary dictionary.txt
-classobfuscationdictionary dictionary.txt

# --- REMOVE OS LOGS ---
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
