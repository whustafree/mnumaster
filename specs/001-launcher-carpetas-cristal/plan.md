# Implementation Plan: mnumaster — Launcher con carpetas automáticas y efecto cristal

**Branch**: `001-launcher-carpetas-cristal` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

## Summary

Launcher de Android nativo que agrupa las apps en carpetas automáticas por tipo, las muestra en paneles de cristal con desenfoque nativo, y ofrece IA con órdenes en lenguaje natural que se ejecutan en el dispositivo. El núcleo (clasificación, ordenación, búsqueda, copias de seguridad) está en Rust y se llama desde Kotlin mediante UniFFI. La interfaz está en Jetpack Compose.

## Technical Context

**Language/Version**: Rust 1.85+ (núcleo, edición 2024), Kotlin 2.x (interfaz y puente Android)

**Primary Dependencies**:
- Núcleo Rust: `uniffi` (puente Kotlin), `rusqlite` (SQLite embebido), `serde` y `serde_json` (copias de seguridad), `strsim` (búsqueda difusa)
- Android: Jetpack Compose (BOM actual), `androidx.core` para `RenderEffect`, `androidx.room` solo si se necesita migración, Android AICore SDK para Gemini Nano
- Compilación: `cargo-ndk` con targets `aarch64-linux-android` y `x86_64-linux-android`

**Storage**: SQLite en el dispositivo (base de datos local del núcleo Rust). Sin servicios externos.

**Testing**: `cargo test` para el núcleo; JUnit para la capa Kotlin; Compose UI Test para flujos de carpetas y temas, en emuladores API 34 y API 37.

**Target Platform**: Android 14 (API 34) a Android 17 (API 37), teléfonos y tabletas.

**Project Type**: mobile-app (launcher) con núcleo compartido en Rust.

**Performance Goals**: abrir carpeta < 300 ms en gama media; búsqueda < 200 ms con 300 apps; arranque del launcher sin bloquear la pantalla de inicio.

**Constraints**: sin conexión para todas las funciones excepto la nube opcional; sin envío de datos de apps a servidores por defecto; el desenfoque requiere API 31+, cubierto por el mínimo API 34.

**Scale/Scope**: hasta 300 apps instaladas; 10 carpetas automáticas por defecto más las del usuario; temas guardados por usuario (límite práctico de 20).

## Constitution Check

- **I. Calidad y código legible**: el núcleo Rust usa `clippy` sin warnings; Kotlin usa `ktlint`. PASS.
- **II. Pruebas automatizadas**: la lógica de categorías se escribe primero con pruebas Rust que fallan; la interfaz tiene Compose UI Test para carpetas, temas y arrastre. PASS.
- **III. Accesibilidad**: los paneles de cristal respetan el tamaño de fuente del sistema; el selector de temas avisa de contraste insuficiente (FR-006). PASS.
- **IV. Rendimiento**: los iconos se cachean en memoria; el análisis de tipos corre en un hilo de fondo del núcleo Rust; la búsqueda usa índice en SQLite. PASS.
- **V. Privacidad**: el motor de IA en dispositivo (AICore) y el motor de reglas no tienen red; la nube está apagada por defecto y muestra los datos antes de cada envío (FR-013). PASS.
- **VI. Documentación clara**: este plan, `research.md`, `data-model.md` y `quickstart.md` quedan en esta carpeta. PASS.

Restricciones de la constitución: Android 14 a 17, Rust en el núcleo, Compose en la interfaz, español e inglés en recursos. PASS.

## Architecture

```
┌──────────────────────────── Android (Kotlin + Compose) ────────────────────────────┐
│  Pantalla de inicio · Cajón de apps · Carpetas de cristal · Selector de temas      │
│  Búsqueda y campo de órdenes IA · Ajustes · Copias de seguridad (UI)               │
│        │                                                                            │
│        │ UniFFI (llamadas síncronas y flujos)                                        │
│        ▼                                                                            │
│  ┌─────────────── Núcleo Rust (mnumaster_core) ───────────────┐   ┌─ AICore ─┐       │
│  │ clasificador  ·  ordenador  ·  búsqueda  ·  motor de reglas │──▶│ Gemini   │       │
│  │ repositorio SQLite  ·  copias de seguridad  ·  temas        │   │ Nano     │       │
│  └────────────────────────────────────────────────────────────┘   └──────────┘       │
│        ▲                                                                            │
│        │ PackageManager / broadcasts de instalación (Kotlin)                        │
└────────────────────────────────────────────────────────────────────────────────────┘
```

## Key Decisions

1. **Rust en el núcleo, Compose en la interfaz.** Un launcher debe usar componentes de Android (intents, pantalla de inicio, widgets). Rust maneja la lógica pura y la persistencia; Kotlin solo traduce.
2. **UniFFI** para generar los enlaces Kotlin desde Rust, sin escribir JNI a mano.
3. **SQLite con `rusqlite`** en el núcleo: una sola base, sin Room, para que la lógica y los datos vivan en el mismo lugar y se puedan probar con `cargo test`.
4. **Clasificación en tres pasos:** (a) categoría que Android declara para la app (`ApplicationInfo.category`); (b) palabras clave del nombre del paquete y del nombre visible; (c) si no hay resultado claro, Gemini Nano o el motor de reglas sugiere carpeta con explicación. Nunca se lee el contenido de las apps.
5. **Asignación manual siempre gana.** Una app movida a mano por el usuario guarda `origen = manual` y la clasificación automática no la vuelve a mover.
6. **Desenfoque con `RenderEffect`** sobre el fondo del panel, con capa translúcida y borde de luz. Compose lo aplica con `Modifier.graphicsLayer { renderEffect = ... }`.
7. **Temas de cristal** guardados en SQLite como filas (tinte, opacidad, borde, texto). El selector calcula el contraste WCAG y avisa si está por debajo de 4.5:1.
8. **IA en dos niveles:** AICore cuando el teléfono lo soporta; si no, el motor de reglas del núcleo. La nube queda apagada y, si el usuario la enciende, muestra los datos antes de enviarlos.

## Project Structure

### Documentation (this feature)

```text
specs/001-launcher-carpetas-cristal/
├── spec.md
├── plan.md              # Este archivo
├── research.md          # Decisiones de tecnología con alternativas descartadas
├── data-model.md        # Entidades y esquema SQLite
├── quickstart.md        # Cómo compilar, ejecutar y probar
└── contracts/
    └── core-api.md      # Interfaz UniFFI entre Kotlin y Rust
```

### Source Code (repository root)

```text
core/                                  # Núcleo Rust (crate mnumaster_core)
├── Cargo.toml
├── src/
│   ├── lib.rs                         # Exporta la API UniFFI
│   ├── classify/                      # Clasificador por categoría, palabras clave y reglas
│   ├── folders/                       # Carpetas automáticas y manuales
│   ├── search/                        # Búsqueda difusa de apps
│   ├── themes/                        # Temas de cristal y contraste WCAG
│   ├── backup/                        # Exportar e importar (JSON versionado)
│   ├── ai/                            # Parser de órdenes y motor de reglas
│   └── store/                         # Repositorio SQLite
├── tests/                             # Pruebas de integración del núcleo
└── uniffi/mnumaster.udl               # Definición de la interfaz UniFFI

app/                                   # Módulo Android (Kotlin + Compose)
├── src/main/
│   ├── java/com/whustafree/mnumaster/
│   │   ├── launcher/                  # Activity HOME, intents, instalación de apps
│   │   ├── ui/home/                   # Pantalla de inicio
│   │   ├── ui/drawer/                 # Cajón de apps
│   │   ├── ui/folder/                 # Carpetas de cristal (RenderEffect)
│   │   ├── ui/theme/                  # Selector y vista previa de temas
│   │   ├── ui/ai/                     # Campo de órdenes y propuestas
│   │   └── core/                      # Puente generado por UniFFI
│   ├── res/values/                    # Textos en español
│   └── res/values-en/                 # Textos en inglés
└── src/androidTest/                   # Compose UI Test (API 34 y 37)

scripts/
└── build-core.ps1                     # cargo-ndk para los targets Android
```

**Structure Decision**: un solo repositorio con dos partes: `core/` (Rust) y `app/` (Android). El núcleo se compila para Android con `cargo-ndk` y se publica como biblioteca `.so` dentro de `app/src/main/jniLibs/`. Las pruebas del núcleo corren en Windows sin emulador.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Dos lenguajes (Rust y Kotlin) | Requisito del usuario: núcleo en Rust | Kotlin puro cumpliría pero no lo pidió el usuario |
| Puente UniFFI | Llamar a Rust desde Compose sin JNI manual | JNI a mano es propenso a errores de memoria |
| Dos motores de IA (AICore y reglas) | Funcionar en todos los teléfonos y mantener la privacidad | Solo AICore dejaría fuera a la mayoría de dispositivos |
