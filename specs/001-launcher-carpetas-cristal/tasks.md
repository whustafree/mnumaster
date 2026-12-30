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
- [ ] T008 Persistencia en SQLite con `rusqlite` según `data-model.md` — **pendiente**: hoy el estado vive en memoria y se pierde al cerrar la app
- [x] T009 API UniFFI (`src/ffi.rs`, `uniffi-bindgen`) según `contracts/core-api.md` — `set_hidden` y `reject_proposal` con `id` quedan pendientes de la tabla de propuestas (ver T008)
- [x] T010 Script `scripts/build-core.ps1`: pruebas, clippy, enlaces Kotlin y `.so` para `arm64-v8a` y `x86_64`

**Verificación núcleo**: 28 pruebas `cargo test` pasan; `clippy --all-targets -D warnings` pasa.

## Fase 2 — Aplicación Android (`app/`)

- [x] T011 Proyecto Gradle: AGP 9.5.3, Gradle 9.6, Kotlin integrado, `minSdk = 34`, `targetSdk = 37`, `compileSdk` 37.1
- [x] T012 Activity HOME que lista apps desde `PackageManager` y las sincroniza con el núcleo Rust
- [~] T013 Pantalla de inicio con carpetas en cuadrícula: hecho. **Cajón de apps completo: pendiente**
- [~] T014 Carpetas de cristal con `RenderEffect` sobre el fondo de pantalla: hecho con respaldo de tinte si no se puede leer el fondo. Arrastre entre carpetas: **pendiente**
- [ ] T015 Selector de temas con vista previa y aviso de contraste — **pendiente** (el núcleo ya tiene `check_contrast`)
- [ ] T016 Campo de órdenes IA con propuesta y botones aceptar/rechazar — **pendiente** (el núcleo ya tiene `ask`, `accept_proposal`, `reject_proposal`)
- [~] T017 Textos en español (`values/`) e inglés (`values-en/`): recursos creados; los nombres de carpeta vienen en español desde el núcleo
- [x] T018 Compose UI Test: abrir la pantalla con carpetas y tocar una carpeta, verificado en API 34
- [ ] T018b Compose UI Test en API 37: el emulador de Android 17 de esta PC se cae (servicio `package` no responde), no se pudo completar en este equipo

## Fase 3 — Verificación

- [x] T019 `cargo test` del núcleo: 28 pruebas OK
- [x] T020 `cargo clippy --all-targets -- -D warnings` sin warnings
- [x] T021a APK de depuración compila (`assembleDebug`) y se instala en emulador API 34
- [ ] T021b Pruebas de interfaz en API 37 (bloqueado por el emulador, ver T018b)
- [ ] T022 Revisión de tráfico de red en pruebas: pendiente (la app no hace conexiones, falta verificarlo con un monitor)
