# ==========================================
# BLINDAGEM EXTREMA LUKS STORE
# ==========================================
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
# REGRAS PARA O APP NÃO QUEBRAR (KEEP)
# ==========================================

# 1. Modelos de dados (O Firebase precisa dos nomes exatos para ler/escrever no banco)
-keep class com.luksstore.clock.KeyEntry { *; }
-keep class com.luksstore.clock.AppButton { *; }

# 2. Firebase e Google Play Services
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# 3. Shizuku (Usa reflection para funcionar)
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# 4. Konfetti (Animação de confete)
-keep class nl.dionsegijn.konfetti.** { *; }
-dontwarn nl.dionsegijn.konfetti.**

# 5. Classes de Segurança e Criptografia (Para não serem apagadas)
-keep class com.luksstore.clock.Integrity { *; }
-keep class com.luksstore.clock.CryptoUtils { *; }
-keep class com.luksstore.clock.StrObfuscator { *; }

# 6. FileProvider (Necessário para o sistema de Atualização OTA funcionar)
-keep class androidx.core.content.FileProvider { *; }

# 7. Remove os Logs (Para ninguém ver o que o app está fazendo no Logcat)
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
}
