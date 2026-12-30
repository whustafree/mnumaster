# mnumaster Constitution

## Core Principles

### I. Calidad y código legible
El código es nativo Android (Kotlin), con nombres claros, funciones pequeñas y una sola responsabilidad por módulo. Se aplica un linter y un formateador antes de cada commit. Ningún warning del compilador se ignora sin justificación escrita.

### II. Pruebas automatizadas
Cada funcionalidad nueva llega con pruebas unitarias para la lógica (ordenación, categorización, búsqueda) y pruebas de interfaz para los flujos principales (abrir app, mover app a categoría, reordenar). La lógica de categorización se escribe primero con pruebas que fallan y luego se implementa.

### III. Accesibilidad
La interfaz respeta el tamaño de texto del sistema hasta el máximo, tiene contraste suficiente en tema claro y oscuro, y todos los iconos y elementos interactivos tienen descripción para lectores de pantalla. Ninguna acción depende solo de gestos complejos: siempre existe una alternativa con toque simple.

### IV. Rendimiento
El launcher debe arrancar rápido, mantener listas y cuadrículas fluidas con más de 300 apps instaladas y consumir poca batería. Las listas de apps se cargan de forma asíncrona y los iconos se cachean. Cualquier cambio que empeore el tiempo de arranque o la fluidez se mide antes de integrarse.

### V. Privacidad
La app no envía a ningún servidor la lista de apps instaladas, las categorías del usuario ni su uso. No incluye analítica ni SDKs publicitarios. Las categorías y preferencias se guardan solo en el dispositivo.

### VI. Documentación clara
Cada funcionalidad pública tiene su especificación en `.specify/`, y el README explica cómo compilar, probar e instalar. Las decisiones de arquitectura importantes se registran en el plan del proyecto.

## Restricciones del proyecto

- **Plataforma:** Android. Versiones soportadas: las últimas cuatro versiones estables, Android 14 (API 34), 15 (API 35), 16 (API 36) y 17 (API 37). Versión objetivo: Android 17 (API 37).
- **Arquitectura:** Rust en el núcleo y Jetpack Compose en la interfaz. La lógica de categorías, ordenación, búsqueda y persistencia vive en una biblioteca Rust compartida, que se compila para Android con el NDK y se llama desde Kotlin mediante UniFFI. Compose se encarga de la pantalla de inicio, los cajones y las carpetas.
- **Efecto cristal:** las carpetas usan desenfoque nativo de Android (`RenderEffect`, disponible desde Android 12) con capa translúcida y borde de luz. Todas las versiones soportadas lo tienen, así que no se necesitan alternativas.
- **Idioma de la interfaz:** español por defecto, con inglés como segundo idioma. Todos los textos van en archivos de recursos, nunca escritos en el código.
- **Tipo de proyecto:** proyecto personal de código abierto. Publicación en Google Play es opcional y se decide más adelante.
- **Pruebas:** la lógica Rust se prueba con `cargo test`; la interfaz con Compose UI Test en emuladores de API 34 y API 37. Cualquier desviación de esta pila se justifica en el plan.

## Definición de "terminado"

Una funcionalidad o versión se considera lista cuando:

1. Compila sin errores ni warnings nuevos.
2. Pasa todas las pruebas unitarias y de interfaz.
3. Funciona en emuladores de Android 14 (API 34) y Android 17 (API 37), y la lógica Rust pasa `cargo test`.
4. Cumple los principios de accesibilidad (tamaño de texto grande y lector de pantalla probados).
5. No introduce envíos de datos a servidores externos (privacidad).
6. Está documentada en el README y en su especificación.

## Governance

La constitución prevalece sobre cualquier otra práctica del proyecto. Cambiar un principio requiere registrar el motivo en este archivo, actualizar la versión y revisar los planes y tareas que dependan de él. Cualquier complejidad adicional debe justificarse en el plan.

**Version**: 1.0.0 | **Ratified**: 2026-12-30 | **Last Amended**: 2026-12-30
