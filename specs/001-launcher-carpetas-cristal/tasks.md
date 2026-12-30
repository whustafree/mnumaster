# Tasks: mnumaster — Launcher con carpetas automáticas y efecto cristal

**Input**: `plan.md`, `spec.md`, `data-model.md`, `contracts/core-api.md`
**Leyenda**: [x] hecho y probado · [ ] pendiente · [~] escrito, pendiente de compilar en esta PC (falta SDK de Android)

## Fase 1 — Núcleo Rust (`core/`)

- [x] T001 Crear crate `core/` con `Cargo.toml` (edición 2024) y `src/lib.rs`
- [x] T002 Clasificador por categoría de Android, palabras clave y "Otras" (`src/classify.rs`) — FR-001
- [x] T003 Carpetas automáticas, asignación manual que prevalece y sincronización de apps (`src/folders.rs`) — FR-001, FR-002, FR-003, edge case de desinstalación
- [x] T004 Búsqueda de apps por prefijo, subcadena y subsecuencia con límite (`src/search.rs`) — FR-007, SC-004
- [x] T005 Temas de cristal: mezcla con opacidad, contraste WCAG en fondo claro y oscuro, color de texto sugerido (`src/themes.rs`) — FR-005, FR-006
- [x] T006 Copias de seguridad en JSON con `schema_version` (`src/backup.rs`) — FR-010
- [x] T007 Órdenes en lenguaje natural con propuesta que el usuario debe aceptar (`src/ai.rs`) — FR-011, motor de reglas de FR-013
- [ ] T008 Persistencia en SQLite con `rusqlite` según `data-model.md` (hoy el estado vive en memoria)
- [ ] T009 Exportar la API UniFFI (`uniffi/mnumaster.udl`) según `contracts/core-api.md`
- [ ] T010 Script `scripts/build-core.ps1` con `cargo-ndk` para `aarch64-linux-android` y `x86_64-linux-android`

## Fase 2 — Aplicación Android (`app/`)

- [ ] T011 [~] Proyecto Gradle con Kotlin 2.x, Compose y `minSdk = 34`, `targetSdk = 37`
- [ ] T012 [~] Activity HOME (`launcher/`) que lista apps desde `PackageManager` y llama a `sync_apps`
- [ ] T013 [~] Pantalla de inicio y cajón de apps en Compose
- [ ] T014 [~] Carpetas de cristal con `RenderEffect` y borde de luz (`ui/folder/`)
- [ ] T015 [~] Selector de temas con vista previa y aviso de contraste (`ui/theme/`)
- [ ] T016 [~] Campo de órdenes IA con propuesta y botones aceptar/rechazar (`ui/ai/`)
- [ ] T017 [~] Textos en `res/values/` (español) y `res/values-en/` (inglés)
- [ ] T018 Compose UI Test de carpetas, temas y arrastre en API 34 y API 37

## Fase 3 — Verificación

- [x] T019 `cargo test` del núcleo sin errores
- [ ] T020 `cargo clippy -- -D warnings` sin warnings
- [ ] T021 Build de la app y pruebas de interfaz en emuladores API 34 y API 37
- [ ] T022 Revisión de tráfico de red: ninguna prueba debe abrir conexiones (constitución, principio V)
