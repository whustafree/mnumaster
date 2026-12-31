# Tasks: mnumaster — Launcher con carpetas automáticas y efecto cristal

**Input**: `plan.md`, `spec.md`, `data-model.md`, `contracts/core-api.md`
**Leyenda**: [x] hecho y verificado · [~] parcial · [ ] pendiente

## Fase 1 — Núcleo Rust (`core/`)

- [x] T001 Crate `core/` (edición 2024) con `Cargo.toml` y `src/lib.rs`
- [x] T002 Clasificador por categoría de Android, palabras clave y "Otras" (`src/classify.rs`) — FR-001
- [x] T003 Carpetas automáticas, asignación manual que prevalece y sincronización (`src/folders.rs`) — FR-001, FR-002, FR-003
- [x] T004 Búsqueda por prefijo, subcadena y subsecuencia con límite (`src/search.rs`) — FR-007
- [x] T005 Temas de cristal: mezcla con opacidad y contraste WCAG en fondo claro y oscuro (`src/themes.rs`) — FR-005, FR-006
- [x] T006 Copias de seguridad JSON con `schema_version` (`src/backup.rs`) — FR-010
- [x] T007 Órdenes en lenguaje natural con propuesta que se confirma (`src/ai.rs`) — FR-011, motor de reglas de FR-013
- [~] T008 Persistencia: el estado completo (carpetas, temas, apps ocultas) se guarda en JSON versionado (`schema_version` 2) en la carpeta privada de la app, vía `export_state`/`import_state`. **Desviación**: se usa JSON en lugar de SQLite de `data-model.md`; SQLite queda como mejora futura
- [x] T009 API UniFFI (`src/ffi.rs`, `uniffi-bindgen`) según `contracts/core-api.md` — `set_hidden` y `reject_proposal` con `id` quedan pendientes de la tabla de propuestas (ver T008)
- [x] T010 Script `scripts/build-core.ps1`: pruebas, clippy, enlaces Kotlin y `.so` para `arm64-v8a` y `x86_64`

**Verificación núcleo**: 28 pruebas `cargo test` pasan; `clippy --all-targets -D warnings` pasa.

## Fase 2 — Aplicación Android (`app/`)

- [x] T011 Proyecto Gradle: AGP 9.5.3, Gradle 9.6, Kotlin integrado, `minSdk = 34`, `targetSdk = 37`, `compileSdk` 37.1
- [x] T012 Activity HOME que lista apps desde `PackageManager` y las sincroniza con el núcleo Rust
- [x] T013 Pantalla de inicio con carpetas, cajón de apps con búsqueda (`LauncherDialogs.kt`) y apps ocultas con opción de mostrarlas
- [~] T014 Carpetas de cristal con `RenderEffect` sobre el fondo de pantalla y colores del tema activo. **Desviación**: mover apps entre carpetas se hace con pulsación larga y menú "Mover a carpeta", no arrastrando
- [x] T015 Selector de temas: lista de temas para aplicar, nuevo tema con opacidad, color del cristal, color del texto y aviso de contraste con sugerencia (`ThemesDialog`)
- [x] T016 Campo de órdenes IA: propuesta con explicación y botones Aceptar/Rechazar; nada cambia sin aceptar (`ProposalDialog`)
- [x] T017 Textos en español (`values/`) e inglés (`values-en/`). Los nombres de carpeta vienen en español desde el núcleo (pendiente traducirlos)
- [x] T018 Compose UI Tests (3): carpetas visibles, abrir carpeta, selector de temas con formulario nuevo. Verificadas en API 34
- [ ] T018b Compose UI Test en API 37: bloqueado en este PC. El emulador de Android 17 (`surfaceflinger` aborta con SIGABRT en `RegionSampling`, y después la app no puede cargar `MainActivity`, código -92). Android 14 funciona con el mismo APK. Pendiente probar en otro emulador o en un teléfono con Android 17

## Fase 3 — Verificación

- [x] T019 `cargo test` del núcleo: 28 pruebas OK
- [x] T020 `cargo clippy --all-targets -- -D warnings` sin warnings
- [x] T021a APK de depuración compila (`assembleDebug`) y se instala en emulador API 34
- [x] T021b Pruebas de interfaz en API 35 y API 36: 3/3 en cada una; API 34: 3/3. API 37 bloqueada (ver T018b)
- [x] T022 Revisión de red: el manifiesto final de la app no pide permiso `INTERNET` (solo el permiso interno de receptores dinámicos). La app no puede abrir conexiones
- [x] T023 Pruebas en Android 15 (API 35) y 16 (API 36): 3/3 en cada una
