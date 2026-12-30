# Data Model: mnumaster

Entidades y esquema SQLite del núcleo Rust (`core/src/store/`).

## Entidades

### App (`apps`)
Aplicación instalada, sincronizada con el sistema.

| Campo | Tipo | Notas |
|---|---|---|
| `package_name` | TEXT PK | Identificador único del paquete |
| `label` | TEXT | Nombre visible |
| `android_category` | INTEGER NULL | `ApplicationInfo.category` declarada por la app |
| `hidden` | INTEGER (0/1) | Ocultar en el cajón (FR-008) |
| `installed_at` | INTEGER | Marca de tiempo Unix |

### Carpeta (`folders`)

| Campo | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PK | |
| `name` | TEXT | Nombre visible, traducible |
| `kind` | TEXT | `auto_type` (automática por tipo), `manual` (creada por el usuario), `ai` (propuesta aceptada) |
| `type_key` | TEXT NULL | Clave del tipo, p. ej. `social`, `games`, `productivity`, `other` |
| `position` | INTEGER | Orden en la pantalla |

### Pertenencia (`folder_apps`)

| Campo | Tipo | Notas |
|---|---|---|
| `package_name` | TEXT FK → apps | |
| `folder_id` | INTEGER FK → folders | |
| `origin` | TEXT | `auto` o `manual`. Una fila `manual` nunca la cambia la clasificación automática (FR-003) |
| `position` | INTEGER | Orden dentro de la carpeta |

Clave primaria: `(package_name)`. Una app está en una sola carpeta.

### Tema de cristal (`glass_themes`)

| Campo | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PK | |
| `name` | TEXT | |
| `tint_argb` | INTEGER | Color del tinte |
| `opacity` | REAL | 0.0 a 1.0 |
| `border_argb` | INTEGER | Color del borde de luz |
| `text_argb` | INTEGER | Color del texto |
| `active` | INTEGER (0/1) | Solo un tema activo |

Regla: `contrast(text_argb, tint_argb blended) >= 4.5` para guardar sin aviso. Si no se cumple, el selector avisa y sugiere un color (FR-006).

### Propuesta de IA (`ai_proposals`)

| Campo | Tipo | Notas |
|---|---|---|
| `id` | INTEGER PK | |
| `prompt` | TEXT | Orden escrita por el usuario |
| `changes_json` | TEXT | Lista de cambios propuestos (JSON) |
| `status` | TEXT | `pending`, `accepted`, `rejected` |
| `created_at` | INTEGER | |

Regla: los cambios solo se aplican cuando `status` pasa a `accepted` (FR-011).

### Ajustes (`settings`)

| Campo | Tipo | Notas |
|---|---|---|
| `key` | TEXT PK | p. ej. `cloud_ai_enabled` (por defecto `0`), `language` |
| `value` | TEXT | |

## Reglas de integridad

- Eliminar una app del sistema borra su fila en `apps` y en `folder_apps`; si su carpeta queda vacía y es `auto_type` o `ai`, se elimina (edge case de la spec).
- Las carpetas `auto_type` se recrean al reclasificar, pero nunca borran apps con `origin = manual`.
- Las copias de seguridad incluyen `folders`, `folder_apps`, `glass_themes` y `settings`, en JSON con campo `schema_version`.

## Índices

- `folder_apps(folder_id, position)` para abrir carpetas rápido.
- `apps(label COLLATE NOCASE)` para búsqueda por prefijo; la búsqueda difusa se hace en memoria sobre el conjunto de apps (≤ 300).
