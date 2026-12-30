# Contrato del núcleo (UniFFI): mnumaster_core

Interfaz pública entre Kotlin y Rust. Se define en `core/uniffi/mnumaster.udl`. Todas las funciones son síncronas salvo `classify_pending`, que devuelve inmediatamente y notifica por callback.

## Apps

- `sync_apps(installed: list<AppInfo>) -> SyncResult`
  - Recibe la lista actual de apps del sistema y devuelve las altas, bajas y cambios.
  - `SyncResult`: `added`, `removed`, `updated` (listas de `package_name`).
- `set_hidden(package_name: string, hidden: boolean) -> void`
- `search_apps(query: string, limit: u32) -> list<AppInfo>`
  - Búsqueda difusa; devuelve en menos de 200 ms con 300 apps (SC-004).

## Carpetas

- `list_folders() -> list<FolderView>`
- `move_app(package_name: string, folder_id: i64) -> void`
  - Marca `origin = manual` (FR-003).
- `create_folder(name: string) -> i64`
- `rename_folder(folder_id: i64, name: string) -> void`
- `delete_folder(folder_id: i64) -> void`
  - Las apps vuelven a "Otras" si era carpeta automática.

## Clasificación

- `classify_pending() -> void`
  - Clasifica las apps sin carpeta. Orden: categoría de Android, palabras clave, motor de IA.
- `subscribe_changes(listener: FolderChangeListener) -> void`
  - Notifica cambios de carpetas al hilo de interfaz.

## Temas

- `list_themes() -> list<GlassTheme>`
- `save_theme(theme: GlassTheme) -> i64`
- `apply_theme(theme_id: i64) -> void`
- `check_contrast(text_argb: u32, tint_argb: u32, opacity: f32) -> ContrastResult`
  - `ContrastResult`: `ratio: f32`, `passes: boolean`, `suggested_text_argb: u32`.

## IA

- `ask(prompt: string) -> AiProposal`
  - Devuelve una propuesta; no cambia nada hasta `accept_proposal`.
- `accept_proposal(proposal_id: i64) -> void`
- `reject_proposal(proposal_id: i64) -> void`
- `ai_status() -> AiStatus`
  - `AiStatus`: `on_device` (AICore), `rules`, `cloud_disabled`.

## Ajustes y copias

- `set_setting(key: string, value: string) -> void`
  - La clave `cloud_ai_enabled` por defecto es `"0"`.
- `export_backup() -> string` (JSON con `schema_version`)
- `import_backup(json: string) -> ImportResult`

## Errores

Todas las funciones devuelven `Result<T, CoreError>`. `CoreError` es un enum con `Storage`, `InvalidInput`, `NotFound` y `Internal`. Kotlin lo muestra al usuario sin detalles técnicos.
