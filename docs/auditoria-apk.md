# Auditoría del APK de mnumaster

Fecha: 2026-12-31 · APK: `app/build/outputs/apk/debug/app-debug.apk` · SHA-256 inicial `4f901bdcc525ca000615be94025b9aa82fee68f4178e24b9a1d31496a4a8fa49`

Herramientas: REA + JADX headless 0.8.0 (`inspect-android-package`, `inspect-apk-signature`), `gradlew lintDebug`, `cargo clippy --all-targets -- -D warnings`, instrumented tests (5/5 en Android 17 real).

## Estado tras las correcciones

- **Lint: 0 errores, 6 avisos** (todos "hay una versión más nueva de la dependencia").
- **Clippy: 0 avisos**.
- **Pruebas de interfaz: 5/5** en Motorola Edge 70 (Android 17).
- **Permisos: 2** (`QUERY_ALL_PACKAGES` y el interno de receptores dinámicos). Sin `INTERNET`, sin almacenamiento.
- **Firma:** solo esquema v2 (firma de depuración); v1 y v3 ausentes.

## Errores encontrados y corregidos

| # | Hallazgo | Corrección |
|---|---|---|
| 1 | `WallpaperManager.getDrawable()` en `GlassStyle.kt` exigía `MANAGE_EXTERNAL_STORAGE` o `READ_WALLPAPER_INTERNAL` y lanzaba `SecurityException` en Motorola (2 errores de lint + crash silenciado) | Se eliminó: el fondo real ya se dibuja con `FLAG_SHOW_WALLPAPER` |
| 2 | Permiso `READ_MEDIA_IMAGES` innecesario (aviso `SelectedPhotoAccess`) | Eliminado del manifiesto y del código |
| 3 | `Locale.getDefault()` leído dentro de un composable (`HomeScreen.kt`), no observable | `LocalLocale.current.platformLocale` |
| 4 | `QUERY_ALL_PACKAGES` marcado como error de política por lint | Justificado en `lint.xml`: los launchers son una excepción legítima (sin él Android 17 solo mostraba 4 apps por visibilidad de paquetes) |
| 5 | `local.properties` con rutas Windows sin escapar | `C\:\\Users\\...` |
| 6 | `android:allowBackup` deprecado desde Android 12 | `android:dataExtractionRules` excluyendo toda copia |
| 7 | Icono adaptativo sin `<monochrome>` y carpeta `mipmap-anydpi-v26` innecesaria (minSdk 34) | `<monochrome>` añadido y carpeta renombrada a `mipmap-anydpi` |
| 8 | `Modifier` no era el primer parámetro opcional en `GlassBox`, `mutableStateOf` para `Long`, 4 strings sin usar, dos sugerencias KTX | Corregidos |

## Mejoras pendientes (priorizadas)

### Alta
1. **Firma de release:** configurar `signingConfigs` con esquemas v1+v2+v3 y activar R8 (`isMinifyEnabled = true` con reglas de conservación para UniFFI/JNA). Hoy el APK es de depuración y sin ofuscación.
2. **Actualización de apps en vivo:** registrar un receiver de `PACKAGE_ADDED` / `PACKAGE_REMOVED` para que las carpetas se actualicen al instalar o borrar una app sin reabrir el launcher.
3. **IA real en el dispositivo:** hoy el "motor de IA" es de reglas locales (palabras clave). Integrar Android AICore (Gemini Nano) para órdenes en lenguaje natural del tipo "pon mis apps de viaje juntas", manteniendo el motor de reglas como respaldo.
4. **Persistencia SQLite:** el estado se guarda en `state.json` (desviación de `data-model.md`). Migrar a SQLite en el núcleo Rust para consultas y copias más robustas.

### Media
5. **Arrastrar apps entre carpetas:** hoy se hace con pulsación larga + menú "Mover a carpeta" (no arrastre directo).
6. **Widgets y atajos:** Smart Launcher permite añadirlos a la pantalla de inicio; mnumaster todavía no los soporta.
7. **Color de borde en el selector de temas:** el borde está fijo en `0x66FFFFFF`; permitir elegirlo y guardarlo.
8. **Nombres de categoría traducidos:** el núcleo devuelve etiquetas en español aunque el idioma del teléfono sea inglés.
9. **Caché de iconos en disco:** los iconos se recargan en cada arranque; persistentarlos reduce el tiempo de inicio.
10. **Contactos en el cajón:** Smart Launcher muestra una sección "CONTACTOS" con acceso rápido a llamadas; mnumaster solo muestra apps.

### Baja
11. **Actualizar dependencias** a las versiones de los 6 avisos de lint (Gradle 9.9.4, Kotlin 2.5.0, etc.).
12. **Reducir componentes exportados:** REA detectó 3 declaraciones exportadas, 2 de ellas procedentes de librerías (`ComponentActivity` y `InitializationProvider`); cerrar las que no se necesiten.
13. **Pruebas de rendimiento y regresión:** medir apertura del cajón y arranque con 155 apps, y probar la persistencia tras reiniciar el teléfono y en Android 14/15/16 tras los últimos cambios.
14. **Sincronización del clima/fecha:** Smart Launcher muestra temperatura junto a la fecha; mnumaster solo muestra fecha.

## Límites de la auditoría

El análisis de REA es estático: no observa ejecución. La firma se inspeccionó pero no se verificó su cadena de confianza (es una clave de depuración). El APK auditado es `debug`; no se generó un build `release`.
