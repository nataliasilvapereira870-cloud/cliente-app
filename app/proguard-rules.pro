# BLINDAGEM EXTREMA
-optimizationpasses 5
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclasses
-verbose
-allowaccessmodification
-overloadaggressively

# Ofusca todos os pacotes e classes para 'a.a.a'
-repackageclasses 'a.a.a'
-obfuscationdictionary dictionary.txt
-classobfuscationdictionary dictionary.txt
-packageobfuscationdictionary dictionary.txt

# ==========================================
# REGRAS PARA O APP NÃO QUEBRAR
# ==========================================
# Modelos (Firebase precisa dos nomes)
-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }

# Firebase e Google Play Services
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Shizuku (Usa reflection)
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Konfetti (Animação)
-keep class nl.dionsegijn.konfetti.** { *; }
-dontwarn nl.dionsegijn.konfetti.**

# Classes de Segurança
-keep class com.luksstore.clock.Integrity { *; }
-keep class com.luksstore.clock.CryptoUtils { *; }
-keep class com.luksstore.clock.StrObfuscator { *; }

# FileProvider (Atualização OTA)
-keep class androidx.core.content.FileProvider { *; }

# Remove Logs
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
