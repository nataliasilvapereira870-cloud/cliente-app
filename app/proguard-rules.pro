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
# Modelos de dados (Firebase precisa dos nomes das variáveis)
-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }

# Firebase e Google
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# Shizuku
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Konfetti (Para a animação não quebrar)
-keep class nl.dionsegijn.konfetti.** { *; }

# Remover Logs
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
