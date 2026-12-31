# Mejoras del Smart Launcher original que podemos añadir a mnumaster

Fuente: análisis estático del APK `ginlemon.flowerfree` 6.6 build 033 con REA + JADX (`smart-launcher-apk/smart-launcher.apk`, evidencia en `docs/smart-launcher-rea.md`) y capturas reales del dispositivo. Lo ya implementado queda marcado ✅.

## Ya incorporadas en esta ronda

| Mejora | Evidencia en el original | Estado en mnumaster |
|---|---|---|
| Panel izquierdo configurable | `feedrss.presentation.panel.FeedRssPanel` ("Tu Feed" al deslizar desde el borde izquierdo) | ✅ `LeftPanel.kt`: elige cualquier app instalada desde Ajustes; modo lista o apertura directa |
| Cajón con riel lateral de categorías | `panels.drawer.view.ScrollLetterIndex` + `panels.drawer.category.CategoryLayout` | ✅ Modo "Lateral" en Ajustes: riel vertical a la derecha + cuadrícula de la categoría elegida |
| Tres estilos de cajón | `DrawerPanel` / `DrawerGridLayoutManager` | ✅ Secciones, Lateral y Lista |
| Arrastre de apps a carpetas | `panels.drawer.category.CategoryLayout.p(ginlemon.flower.DndLayer, b93)` | ✅ `DragDropFolder.kt` |
| Reloj con temperatura | Captura de `HomeScreen` ("jue, 31 de diciembre 🌙 18°C") | ✅ Clima opcional por ciudad |

## Pendientes, ordenadas por valor

### Alta
1. **Feed RSS / noticias real dentro del panel izquierdo.** Smart Launcher usa `FeedRssPanel` + `FeedRssDatabase` + `TypesenseFeedModel` para mostrar noticias de fuentes RSS sin salir del launcher. Nuestro panel ya abre apps (p. ej. Google News), pero aún no renderiza noticias: podríamos añadir un modo "Feed RSS" con fuentes configurables y caché local, respetando el consentimiento de red.
2. **Iconos y fondos personalizables por categoría.** El original tiene `pickers.iconPicker.EditCategoryIconRequest` y `pickers.addPicker.model.DrawerCategoryExtraInfo` (color, icono y título propios por categoría). En mnumaster las carpetas siempre muestran los 4 primeros iconos: añadir icono personalizado y color de acento por carpeta acercaría mucho el aspecto.
3. **Favoritos editables por arrastre.** En Smart Launcher la fila inferior se reordena y se sustituye manteniendo pulsado. Hoy nuestros 4 favoritos son fijos (`FAVORITE_HINTS`): guardar la lista elegida en SQLite y permitir reordenarlos.
4. **Páginas / pantallas múltiples con widgets de Android.** Smart Launcher permite añadir widgets del sistema y páginas además de las categorías. Ya tenemos un widget propio; faltaría un `AppWidgetHost` para alojar widgets de terceros en la pantalla principal.

### Media
5. **Notificaciones / badges en iconos** (`ShortcutBadge`-like): contadores en favoritos y apps del cajón.
6. **Atajos de app al mantener pulsado** (acciones de `shortcuts.xml` de cada app instalada, p. ej. "Nuevo mensaje"), usando `ShortcutManager` / `LauncherApps.getShortcuts`.
7. **Modo profesional / perfiles** (`Activar modo profesional` visto en la captura de perfil, y roles de launcher): perfiles de trabajo/personales con carpetas separadas.
8. **Bloqueo de apps con huella/PIN** y carpeta segura para las apps ocultas.
9. **Temas compartidos / galería de estilos** con importación y exportación del estado (ya tenemos `export_state`/`import_state` en el núcleo; falta la interfaz).
10. **Copia de seguridad y restauración** completa (SQLite + ajustes) hacia un archivo elegido por el usuario.
11. **Búsqueda inteligente combinada** (apps + contactos + cálculos + URLs), ampliando `searchApps` del núcleo.

### Baja / detalle
12. **Animaciones de transición entre paneles** (deslizar el panel izquierdo y abrir el cajón con curva de Smart Launcher en vez de aparición instantánea).
13. **Selector de fuentes del reloj y tamaño de iconos** en Personalizar.
14. **Modo oscuro/claro automático según el fondo de pantalla**, con detección de luminancia.
15. **Ajuste de gestos por separado** (arriba, izquierda, derecha, doble toque, pellizco) con acciones configurables.

## Nota sobre viabilidad

El APK de Smart Launcher está ofuscado con R8 (19.748 clases, nombres `A0`, `mj1`), así que no hay código reutilizable: estas mejoras se reconstruyen desde el comportamiento observado y las clases conservadas, manteniendo el núcleo en Rust y la privacidad por defecto (nada de red salvo activación explícita).
