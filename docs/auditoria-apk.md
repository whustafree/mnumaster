# Auditoría del APK de mnumaster

Fecha: 2026-12-31 · APK auditado inicialmente: `app/build/outputs/apk/debug/app-debug.apk` (SHA-256 `4f901bdcc525ca000615be94025b9aa82fee68f4178e24b9a1d31496a4a8fa49`)

Herramientas: REA + JADX headless 0.8.0 (`inspect-android-package`, `inspect-apk-signature`, `inspect-android-class`), `gradlew lintDebug`, `cargo clippy --all-targets -- -D warnings`, instrumented tests.

## Estado final

- **Lint: 0 errores, 0 avisos**.
- **Clippy: 0 avisos**; **35 pruebas Rust** y **5/5 pruebas de interfaz** en API 34, 35 y 36.
- **Build release**: `app-release.apk` (13,6 MB), R8 activo (clases reducidas de 7.931 a 4.176), **firma v1 + v2 + v3** (esquema más fuerte: v3).
- **Componentes exportados**: solo `MainActivity` (obligatorio para HOME/LAUNCHER). La `ComponentActivity` de librería quedó cerrada.
- **Privacidad**: sin `INTERNET` por defecto en el comportamiento; se eliminaron los 3 componentes de `datatransport` que ML Kit inyectaba para subir telemetría a Google. `INTERNET` solo se usa si el usuario escribe una ciudad en Ajustes para ver el clima; la IA corre en el dispositivo (Gemini Nano / reglas locales) y no envía órdenes ni listas de apps.

## Errores de la primera auditoría (corregidos)

| # | Hallazgo | Corrección |
|---|---|---|
| 1 | `WallpaperManager.getDrawable()` exigía `MANAGE_EXTERNAL_STORAGE` / `READ_WALLPAPER_INTERNAL` y lanzaba `SecurityException` (2 errores de lint) | Eliminado: el fondo real se dibuja con `FLAG_SHOW_WALLPAPER` |
| 2 | `READ_MEDIA_IMAGES` innecesario (`SelectedPhotoAccess`) | Eliminado |
| 3 | `Locale.getDefault()` en un composable | `LocalLocale.current.platformLocale` |
| 4 | `QUERY_ALL_PACKAGES` marcado como error de política | Justificado en `lint.xml` (los launchers son excepción legítima) |
| 5 | `local.properties` mal escapado | Corregido |
| 6 | `allowBackup` deprecado | `dataExtractionRules` excluyendo toda copia |
| 7 | Icono adaptativo sin `<monochrome>` y carpeta `-v26` obsoleta | Añadido `<monochrome>` y renombrada a `mipmap-anydpi` |
| 8 | `Modifier` fuera de orden, `Long` boxeado, strings sin usar, sugerencias KTX | Corregidos |
| 9 | `androidx.test.ext:junit:1.4.0` no existe | Bajado a `1.3.0` (última estable) |
| 10 | `CALL_PHONE` implicaba hardware de telefonía en ChromeOS | `<uses-feature android:name="android.hardware.telephony" android:required="false" />` |
| 11 | `release.properties` con `\` rompía `validateSigningRelease` | Rutas normalizadas a `/` |
| 12 | ML Kit enviaba telemetría automática (`TransportRuntime`) | Eliminados `TransportBackendDiscovery`, `JobInfoSchedulerService` y `AlarmManagerSchedulerBroadcastReceiver` |
| 13 | Control "Glass blur" sin efecto tras eliminar el acceso al fondo | Retirado de Personalizar |
| 14 | Fecha con plantilla española en un sistema inglés ("Thursday, 31 de December") | Plantilla según idioma del dispositivo |

## Las 14 mejoras solicitadas, ejecutadas

| # | Mejora | Resultado |
|---|---|---|
| 1 | Build release firmado + R8 | `app-release.apk`, v1+v2+v3, `proguard-rules.pro` conserva UniFFI/JNA/ML Kit |
| 2 | Actualizar apps en vivo | `PackageChangedReceiver` + `AppChangeNotifier` en `PACKAGE_ADDED`/`REMOVED`/`REPLACED` |
| 3 | IA real en dispositivo | `OnDeviceAi.kt` con `com.google.mlkit:genai-prompt` (Gemini Nano) y respaldo al motor de reglas; se indica el motor activo en Ajustes |
| 4 | Persistencia SQLite | `core/src/store.rs` (`rusqlite` bundled), `Launcher::open`/`persist_to`; prueba de ida y vuelta |
| 5 | Arrastrar apps entre carpetas | `DragDropFolder.kt`: arrastre tras pulsación larga a chips de destino + menú de opciones |
| 6 | Widgets y atajos | `MnuWidgetProvider` (`widget_clock.xml`), `shortcuts.xml` (cajón, temas, ajustes) |
| 7 | Color del borde en temas | 6 presets de borde en `ThemesSheet`, guardado en SQLite |
| 8 | Nombres de categoría traducidos | `FolderType::label(locale)` en el núcleo, español e inglés |
| 9 | Caché de iconos en disco | `AppIcons.kt` guarda PNG en `cacheDir/icons` |
| 10 | Contactos en el cajón | `ContactsRepository.kt`, sección CONTACTOS con permiso bajo demanda y llamada |
| 11 | Actualizar dependencias | Gradle 9.9.4, Kotlin 2.5.0, Activity 1.13.1, Core 1.20.0, Lifecycle 2.11.1, JNA 5.19.1 |
| 12 | Cerrar componentes exportados | Solo `MainActivity` exportada; `ComponentActivity` de librería cerrada |
| 13 | Pruebas de rendimiento y persistencia | Arranque ~2,0 s / ~1,9 s con caché; `clock_small` persiste tras `force-stop`; 5/5 en API 34/35/36 |
| 14 | Temperatura junto a la fecha | `WeatherRepository.kt` (Open-Meteo), solo si el usuario configura una ciudad |

## Ronda de velocidad, panel izquierdo y cajón lateral

Mediciones en Motorola Edge 70 (Android 17), antes → después:

| Métrica | Antes | Después |
|---|---|---|
| Home visible | 90–100 ms | **76–89 ms** |
| Hoja de carpeta | 137 ms | **136–159 ms** |
| Cajón visible | 317–393 ms | **392 ms** (incluye riel lateral) |
| Arranque en frío (`am start -W`) | ~995 ms | **~970–1008 ms** |

Optimizaciones aplicadas:
- `syncApps` y la escritura completa de SQLite solo ocurren al arrancar o si `SyncSummary` reporta apps añadidas/eliminadas (antes se reescribían las 155 filas en cada cambio de ajuste o tema).
- `produceState(version)` pasó a ser de solo lectura; `launcher.searchApps` y `launcher.allFolders` salieron del hilo principal.
- Comprobación de Gemini Nano (`Generation.getClient().checkStatus()`) diferida hasta abrir Ajustes, fuera del arranque en frío.
- En la home se decodifican solo los 4 iconos de vista previa por carpeta + favoritos; el resto se cargan en IO al abrir el cajón, con caché PNG en disco.

Funciones nuevas tomadas del original:
- **Panel izquierdo configurable** (`LeftPanel.kt`, inspirado en `FeedRssPanel`): ‹ o deslizamiento desde el borde izquierdo abre las apps elegidas en Ajustes; modo opcional de apertura directa de la primera app.
- **Cajón lateral** (`SideCategoryRail`, inspirado en `ScrollLetterIndex`): riel vertical de categorías a la derecha + cuadrícula de la categoría seleccionada. Ajustes ofrece 3 estilos: Secciones, Lateral y Lista.
- Lista de mejoras pendientes extraídas del APK original: `docs/mejoras-smart-launcher.md`.

## Límites

- El análisis de REA es estático: no observa ejecución. La firma del release es autofirmada (clave local en `~/.mnumaster/release.jks`), no una clave de Google Play.
- Verificación final: las 5 pruebas pasan en API 37 (Motorola Edge 70) con el build final, y el APK release firmado quedó instalado y activo como launcher predeterminado.
