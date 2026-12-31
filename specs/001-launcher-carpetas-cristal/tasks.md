# Tasks: mnumaster — Launcher con carpetas automáticas y efecto cristal

**Input**: `plan.md`, `spec.md`, `data-model.md`, `contracts/core-api.md`
**Leyenda**: [x] hecho y verificado · [~] parcial · [ ] pendiente

## Fase 1 — Núcleo Rust (`core/`)

- [x] T001 Crate `core/` (edición 2024) con `Cargo.toml` y `src/lib.rs`
- [x] T002 Clasificador por categoría de Android, palabras clave y "Otras" (`src/classify.rs`) — FR-001. Etiquetas traducidas a español e inglés según el idioma del teléfono
- [x] T003 Carpetas automáticas, asignación manual que prevalece y sincronización (`src/folders.rs`) — FR-001, FR-002, FR-003
- [x] T004 Búsqueda por prefijo, subcadena y subsecuencia con límite (`src/search.rs`) — FR-007
- [x] T005 Temas de cristal: mezcla con opacidad y contraste WCAG en fondo claro y oscuro (`src/themes.rs`) — FR-005, FR-006
- [x] T006 Copias de seguridad JSON con `schema_version` (`src/backup.rs`) — FR-010
- [x] T007 Órdenes en lenguaje natural con propuesta que se confirma (`src/ai.rs`) — FR-011, motor de reglas de FR-013
- [x] T008 Persistencia SQLite con `rusqlite` (`src/store.rs`): `Launcher::open` / `persist_to`, tablas `apps`, `assignments`, `themes`, `meta`; ajustes, temas, apps ocultas y nombres de carpeta sobreviven al reinicio. Prueba `sqlite_roundtrip_keeps_folders_themes_and_settings`
- [x] T009 API UniFFI (`src/ffi.rs`, `uniffi-bindgen`) según `contracts/core-api.md`, ampliada con ajustes, renombrar/ocultar categorías e idioma
- [x] T010 Script `scripts/build-core.ps1`: pruebas, clippy, enlaces Kotlin y `.so` para `arm64-v8a` y `x86_64`

**Verificación núcleo**: 35 pruebas `cargo test` pasan; `clippy --all-targets -D warnings` pasa.

## Fase 2 — Aplicación Android (`app/`)

- [x] T011 Proyecto Gradle: AGP 9.5.3, Gradle 9.9.4, Kotlin 2.5.0, Compose BOM 2026.12.00, `minSdk = 34`, `targetSdk = 37`, `compileSdk` 37.1
- [x] T012 Activity HOME que lista apps desde `PackageManager` (`QUERY_ALL_PACKAGES`) y las sincroniza con el núcleo Rust; receptor de `PACKAGE_ADDED`/`PACKAGE_REMOVED` para actualizar en vivo
- [x] T013 Pantalla de inicio estilo Smart Launcher: fondo real (`FLAG_SHOW_WALLPAPER`), reloj con fecha y clima opcional, carpetas con vista previa de 4 iconos, favoritos, Smart search, menú de inicio y personalización
- [x] T014 Carpetas de cristal con tinte, borde y color del tema activo. Arrastre de apps a otras carpetas (`DragDropFolder.kt`) además del menú de opciones por app
- [x] T015 Selector de temas: aplicar/crear con opacidad, color del cristal, color del borde, color del texto y aviso de contraste con sugerencia
- [x] T016 Órdenes IA: Gemini Nano en dispositivo (`com.google.mlkit:genai-prompt`) con respaldo al motor de reglas; propuesta con explicación y botones Aceptar/Rechazar
- [x] T017 Textos y nombres de carpeta en español e inglés según el idioma del sistema
- [x] T018 Compose UI Tests (5): carpetas, abrir carpeta, menú/personalización, ajustes desde el cajón, cajón y temas
- [x] T018b Compose UI Test en API 37: 5/5 en dispositivo real Motorola Edge 70 (Android 17) con el build final

## Fase 3 — Verificación

- [x] T019 `cargo test` del núcleo: 35 pruebas OK
- [x] T020 `cargo clippy --all-targets -- -D warnings` sin warnings
- [x] T021a APK de depuración y **release firmado** (`assembleRelease` con R8, esquemas v1+v2+v3) compilan
- [x] T021b Pruebas de interfaz: 5/5 en API 34, 35, 36 (emuladores) y 37 (dispositivo real) tras todos los cambios
- [x] T022 Revisión de red: no se envían listas de apps. Se eliminaron los componentes de `datatransport` de ML Kit para bloquear su telemetría. `INTERNET` solo se usa si el usuario configura una ciudad para el clima; la IA es local y no envía órdenes a servidores
- [x] T023 Pruebas en Android 15 (API 35) y 16 (API 36): 5/5 en cada una
- [x] T024 Rendimiento y persistencia: arranque en frío ~2,0 s (~1,9 s con caché de iconos en disco); `clock_small=true` persiste tras `force-stop` y relanzamiento; base SQLite con 18 apps/filas verificada en el dispositivo
- [x] T025 Otros: widget de reloj, atajos de la app, caché de iconos en disco, sección de Contactos en el cajón, componentes exportados cerrados (solo `MainActivity`), `lintDebug` 0 errores y 0 avisos

- [x] T026 Velocidad: syncApps y escritura SQLite solo al arrancar/cambiar apps; búsqueda y carga de apps fuera del hilo principal; comprobación de Gemini Nano diferida a Ajustes; solo 4 iconos por carpeta en la home y el resto en segundo plano al abrir el cajón. Medido en Motorola Edge 70: home 76 ms, carpeta 159 ms, cajón 392 ms, arranque en frío ~0,9-1,0 s
- [x] T027 Panel izquierdo configurable (`LeftPanel.kt`): deslizando desde el borde izquierdo o tocando ‹ se abren las apps elegidas desde Ajustes, con modo de apertura directa
- [x] T028 Cajón lateral estilo Smart Launcher (`SideCategoryRail`): 3 estilos configurables (Secciones, Lateral, Lista)

- [x] T029 **Barra de favoritos editable**: `FavoritesSetupSheet` permite añadir, cambiar, reordenar y quitar cualquier app instalada (máx. 6), con botón ✎ en la barra y persistencia en SQLite (`settings.favorites`)
- [x] T030 Páginas modulares (`PageManagerSheet`, `AnimatedContent`): Inicio, Todas las apps, Búsqueda, Noticias y Widgets; añadir/quitar/reordenar, página predeterminada y transición (slide/fade/zoom/none)
- [x] T031 Tema Ambient (`AmbientControl`): selector de imagen con Photo Picker sin permisos de almacenamiento, color dominante → tema de cristal; galería ampliada a 6 temas
- [x] T032 Feed RSS/Atom propio (`RssRepository`, `NewsPage`): añadir fuentes, lectura local e importación/exportación OPML
- [x] T033 Widgets reales de Android (`WidgetsHost`): `AppWidgetHost`, selector del sistema, pila deslizable y portada recordada
- [x] T034 Distintivos de notificación locales (`MnuNotificationListener`): sin envío de datos
- [x] T035 PIN/biometría y Espacio Privado (`Security`): hash FNV del PIN, `KeyguardManager` y detección de perfil privado
- [x] T036 Personalización por carpeta (`FolderCustomSheet`): icono, tinte, estilo de vista previa y toque = abrir primera app
- [x] T037 Búsqueda mejorada (`quick_answer` en Rust): cálculos, conversiones y motores web
- [x] T038 Pegatinas y notas (`Stickers.kt`): pegar desde portapapeles, mover y borrar
- [x] T039 Copia/restauración con interfaz (`BackupSheet`) mediante SAF
- [x] T040 Fuentes y escala (`FontSheet`), gestos configurables (`GesturesSheet`), clima detallado, escala de grises, diseño horizontal y scroll infinito

- [x] T041 Alineación de comportamiento con Smart Launcher: toque en carpeta = abrir primera app / deslize hacia arriba = abrir carpeta / pulsación larga = personalizar; **Tema Ambient real** desde `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` + `OnColorsChangedListener` sin permisos; cajón con todas las apps desde arriba y posición de scroll recordada; deslize horizontal continuo entre páginas; próxima alarma en el reloj; vista previa local de notificaciones al mantener pulsada una app

## Estado

- Todas las tareas verificadas: 10/10 pruebas en Android 17 (Motorola Edge 70), lint 0 errores/0 avisos, 36 pruebas Rust. Build release firmado instalado y activo como launcher predeterminado en el teléfono.
