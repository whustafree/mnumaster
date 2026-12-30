# Research: mnumaster

Decisiones técnicas tomadas para el plan, con las alternativas descartadas.

## 1. Lenguaje del núcleo

- **Decisión:** Rust (edición 2024) para clasificación, ordenación, búsqueda, temas, copias de seguridad y persistencia.
- **Razón:** pedido por el usuario; memoria segura, pruebas rápidas con `cargo test` y el mismo código en Windows y Android.
- **Descartado:** Kotlin puro (más simple, pero no cumple la preferencia del usuario); Slint o Xilem para la interfaz (el launcher necesita componentes nativos de Android como la pantalla de inicio e intents).

## 2. Puente Rust ↔ Kotlin

- **Decisión:** UniFFI, que genera los enlaces Kotlin desde una definición de interfaz.
- **Descartado:** JNI manual (propenso a errores); `jni` crate directo (más código repetitivo).

## 3. Persistencia

- **Decisión:** SQLite con `rusqlite` dentro del núcleo.
- **Descartado:** Room (obliga a la lógica en Kotlin, no se puede probar desde Rust); archivos JSON (no escala bien con índices de búsqueda).

## 4. Efecto cristal

- **Decisión:** `RenderEffect` (blur) con capa translúcida y borde de luz, disponible desde Android 12 y cubierto por el mínimo API 34.
- **Descartado:** `RenderScript` (obsoleto); blur por shader en Rust (complejo, sin ganancia visible).

## 5. Clasificación de apps

- **Decisión:** categoría oficial de Android (`ApplicationInfo.category`) primero, palabras clave después, IA después solo si no hay resultado claro.
- **Descartado:** leer el contenido o los permisos de la app (viola la privacidad); depender solo de palabras clave (poco preciso con nombres en otros idiomas).

## 6. IA en dispositivo

- **Decisión:** Android AICore con Gemini Nano cuando el teléfono lo soporte; motor de reglas del núcleo como respaldo.
- **Riesgo:** la disponibilidad de Gemini Nano depende del modelo del teléfono. El motor de reglas garantiza que la función existe en todos.
- **Descartado:** IA en la nube por defecto (viola la privacidad de la constitución).

## 7. Contraste de temas

- **Decisión:** cálculo WCAG 2.x de luminancia relativa; mínimo 4.5:1 para texto normal.
- **Razón:** estándar público y fácil de probar en Rust.
