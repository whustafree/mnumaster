# UniFFI y JNA cargan clases y bibliotecas nativas por reflexión
-keep class uniffi.mnumaster_core.** { *; }
-keep class com.sun.jna.** { *; }
-keep interface com.sun.jna.** { *; }
-dontwarn com.sun.jna.**

# Componentes declarados en el manifiesto
-keep class com.whustafree.mnumaster.MainActivity { *; }
-keep class com.whustafree.mnumaster.PackageChangedReceiver { *; }
-keep class com.whustafree.mnumaster.MnuWidgetProvider { *; }

# ML Kit GenAI
-keep class com.google.mlkit.genai.** { *; }
-dontwarn com.google.mlkit.genai.**
