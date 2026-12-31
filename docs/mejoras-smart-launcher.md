# Mejoras para mnumaster extraídas de Smart Launcher (REA + web oficial)

Fecha: 2026-12-31.

## Fuentes de evidencia

1. **APK original** `ginlemon.flowerfree` 6.6 build 033 (`versionCode 660330`, `minSdk 24`, `targetSdk 36`, compilado con SDK 37), extraído del Motorola Edge 70 y analizado con **REA + JADX headless 0.8.0 + apktool 2.11.0**:
   - `inspect-android-package`: 33 permisos, 19.748 clases DEX (R8 ofuscado), 1.321 recursos.
   - `decode-android-resources --locale es`: **1.444 cadenas** de la interfaz original.
   - `search-android-classes` / `inspect-android-class`: clases conservadas de cada subsistema.
   - Evidencia guardada en `%TEMP%\sl-full-ev.json` y `%TEMP%\sl-res-ev.json`; resumen previo en `docs/smart-launcher-rea.md`.
2. **Web oficial** `https://www.smartlauncher.net/`, `/features/`, `/blog` y `https://docs.smartlauncher.net/changelog`, `/faq`.

## Ya implementado en mnumaster (esta ronda y anteriores)

| Mejora | Evidencia en el original | Implementación actual |
|---|---|---|
| Clasificación automática por categorías + manual | `askCategoryConfirmation`, `addCategory`, `addFolder` | Núcleo Rust `classify.rs`/`folders.rs`, manual siempre gana |
| Cajón separado por secciones y riel lateral | `ScrollLetterIndex`, `CategoryLayout`, `DrawerGridLayoutManager`, `categoryBar` | 3 estilos: Secciones, Lateral y Lista |
| Panel izquierdo configurable | `feedrss.presentation.panel.FeedRssPanel`, `feed_add_description` | `LeftPanel.kt`: apps elegidas en Ajustes o apertura directa |
| Arrastre de apps a carpetas | `CategoryLayout.p(DndLayer, b93)` | `DragDropFolder.kt` |
| Temas de cristal, color/opacidad/borde | `acrylicTheme`, `blurEffect`, `changeColor`, `accent_color` | `GlassThemeView` + editor con contraste WCAG |
| Clima junto a la fecha | `weather`, `weather_provider`, `search_bar_weather_settings` | `WeatherRepository.kt` (Open-Meteo, solo si se configura ciudad) |
| Búsqueda de apps y contactos | `searchBarHint`, `search` | `searchApps` + `ContactsRepository` |
| Favoritos y Smart search | Captura de `HomeScreen` | Fila de 4 favoritos + barra inferior |
| Widget y atajos | `WidgetPickerActivity`, `ShortcutPickerActivity` | `MnuWidgetProvider`, `shortcuts.xml` |
| Gestos básicos | `enableGestures`, `mission_step_swipe_up_to_open_app_page` | Deslize arriba (cajón) e izquierda (panel) |
| Apps ocultas | `HiddenAppsActivity`, `preferences.activities.*` | `HiddenSheet` + `set_hidden` |

## Lista priorizada de mejoras (✅ todas implementadas en mnumaster)

> Las 18 mejoras de esta lista quedaron implementadas: barra de favoritos editable, páginas modulares, tema Ambient, RSS/OPML, widgets reales, badges locales, PIN/Espacio Privado, personalización por carpeta, búsqueda con cálculos, pegatinas, copias, fuentes, gestos, clima detallado, grises, diseño horizontal y galería de temas.

### Prioridad ALTA (impacto visible / arquitectura)

| # | Mejora | Evidencia exacta del original | Implementación en mnumaster |
|---|---|---|---|
| 1 | **Páginas modulares** (Home, Apps, Search, News; añadir, quitar, reordenar y elegir página predeterminada) | Web: *"modular launcher composed of pages that can be moved, removed, or added"*; recursos `page_management`, `add_widget_page`, `remove_widget_page`, `feature_default_home_page`, `brick_menu_page_manager_description` | Modelo de páginas en el núcleo Rust + `HorizontalPager` en Compose; la pantalla de inicio, el cajón y el panel pasan a ser páginas configurables, no modales fijos |
| 2 | **Tema Ambient / Acrílico automático desde el fondo de pantalla** | `ambientTheme`, `acrylic_theme_descr` ("superficies teñidas para coincidir con los colores de tu fondo"), `blur_radius`, `blur_vibrancy`; web: *"Ambient Theme technology"* | Extraer paleta dominante del fondo (solo con consentimiento de lectura o capturando el fondo actual sin permiso mediante `FLAG_SHOW_WALLPAPER` + análisis de la imagen ya en memoria) y proponer tinte/borde automáticos; mantener el editor manual encima |
| 3 | **Feed RSS / noticias propio + importación OPML** | `FeedRssPanel`, `FeedRssDatabase`, `feedrss.presentation.addFeed`, `feedSourcePicker`, `import_opml_file`, `add_feed_rss`, `manage_news_sources`, `SmartLauncherFeedOpmlProvider`; blog: *Beaky News* | Sustituir o complementar el panel izquierdo con un lector RSS local con caché en SQLite, vista previa de fuentes (`preview` antes de añadir), OPML import/export y modo lectura; **sin** subir feeds a servidores ("Recomendar este feed" sería opcional y explícito) |
| 4 | **Widgets de Android y pilas de widgets** (`AppWidgetHost`) | `WidgetPickerActivity`, `widgets.config.WidgetOptionActivity`, `widgets.stack.config.StackWidgetConfigActivity`, `edit_stack`, `widget_stack_title`, `stack_auto_rotation_title`; web: *"position any item with great precision"* | Alojar widgets de terceros con `AppWidgetHostView` en la home, permitir apilar 2+ widgets deslizando entre ellos y recordar el widget "portada" al volver a casa |
| 5 | **Favoritos editables y fluid grid** | Web: *"Fluid Grid System keeps icons and widgets balanced"*; `extra_home_pages`, `makeSecondaryPagesDarker` | Guardar favoritos elegidos en SQLite (hoy son fijos), permitir reordenarlos y una cuadrícula adaptativa que acomode distintos tamaños sin huecos |

### Prioridad MEDIA

| # | Mejora | Evidencia exacta | Implementación |
|---|---|---|---|
| 6 | **Notificaciones / badges y vista previa al mantener pulsado** | `BIND_NOTIFICATION_LISTENER_SERVICE`, `ginlemon.notifications.listener.NotificationListener`, `brick_menu_notifications_description`, `notificationCount`, `notification_previews` ("muestra notificaciones de una app al mantener pulsado"), `mission_notifications_pro_tip` ("los datos permanecen en el dispositivo") | Servicio `NotificationListenerService` **solo local** (cero envío a red) para contar y mostrar badges en favoritos/cajón y abrir el panel de notificaciones desde la barra |
| 7 | **PIN / Espacio Privado** | `USE_BIOMETRIC`, `insertPINTitle`, `securityPIN`, `create_private_space`, `hide_private_space`, `private_space_descr`, `hidden_apps` | Bloquear la lista de apps ocultas con PIN o biometría (`BiometricPrompt`) y acceso a `Android Private Space` en Android 15+ cuando exista |
| 8 | **Icono, color y estilo de vista previa por carpeta** | `EditCategoryIconRequest`, `DrawerCategoryExtraInfo`, `folderBackgroundColorTitle`, `folder_icons`, `folder_preview_style` (Recortados/Dentro/Salientes), `immersiveFolders`, `open_first_app_in_folder`, `feature_swipe_up_folder_descr` | Editor por carpeta: icono propio, tinte, estilo de vista previa y toque = abrir primera app / deslize = abrir carpeta |
| 9 | **Búsqueda mejorada (calculadora, conversiones, motores web, ajustes)** | `feature_enanched_search_descr` ("abreviaturas, conversiones de unidades, seguimiento de envíos y apertura directa de sitios web"), `add_search_engine`, `mission_search_math_title` | Ampliar `core/src/search.rs` + página de búsqueda: `2+2`, `100 USD a EUR`, accesos directos a ajustes y motores definidos por el usuario, sin envío por defecto |
| 10 | **Pegatinas y notas de texto en la home** | Blog *"The sticky update"* (6.6 build 010), `mission_sticker_title`, `drawingToolStickerWidgetTitle`, `drawingToolTextWidgetTitle` | Copiar imagen/texto desde otra app y pegarlo como sticker redimensionable en la pantalla principal, guardado en SQLite |
| 11 | **Copia de seguridad, restauración e importación** | `backup_and_restore`, `backupFromFile`, `createNewBackup`, `importNovaBackup`, `backupPrivacyInfo`; `export_state`/`import_state` ya existen en nuestro núcleo | Interfaz de exportar/importar un archivo de configuración (con aviso de privacidad) e importar desde otros launchers soportados |
| 12 | **Fuentes personalizadas (títulos, cuerpo y widgets)** | `fontPicker.FontPickerActivity`, `titleFont`, `bodyFont`, `systemFonts`, `font_size`, `applyCustomFontToWidget` | Selector de fuentes del sistema y `.ttf` importados, aplicables al reloj, nombres de carpeta y cajón |

### Prioridad BAJA / pulido

| # | Mejora | Evidencia exacta | Implementación |
|---|---|---|---|
| 13 | **Gestos configurables por acción** | `gestures`, `doubleTap`, `homeDoubleTap`, `dualSwipeDown`, `dualSwipeLeft`, `pinchIn`, `pinchOut`, `infinitePageScroll`, `pageTransitionTitle` (Carrusel, Cascada, Cubo, Curva, Desvanecer, Deslizar, Zoom) | Panel de gestos donde cada gesto se asocia a una acción (cajón, panel izquierdo, búsqueda, notificaciones, pantalla de ajustes) + selector de transición |
| 14 | **Proveedores de clima y pronóstico completo** | `weather_provider`, `weather_humidity`, `weather_pressure`, `weather_uv_index`, `weather_sunrise`, `weather_sunset`; blog: *AccuWeather* | Añadir humedad, UV, amanecer/atardecer y selector de proveedor, manteniendo la ciudad vacía = sin conexión |
| 15 | **Escala en grises, modo de pantalla y brillo** | FAQ: *Grayscale mode*, `ScreenLockMethod`, `EXPAND_STATUS_BAR`, `WRITE_SETTINGS`, `VIBRATE` | Modo monocromo opcional y doble toque para expandir notificaciones (si el sistema lo permite) |
| 16 | **Diseños independientes para horizontal / plegables** | `enable_phone_landscape_layout`, `enable_phone_landscape_layout_descr`; blog: *"Independent layouts for Android foldables"* | Configuración separada para pantallas bajas/anchas: columnas, favoritos y visibilidad de paneles |
| 17 | **Comunidad de temas y galería** | `themeCommunity.CommunityThemesActivity`, `PublishThemeActivity`, `themeLibrary.ThemeLibraryActivity` | Galería local de temas con importación/exportación por archivo o enlace (sin cuenta ni telemetría) |
| 18 | **Animación de ventana a icono y transiciones suaves** | `animate_window_to_icon_title`, `animate_window_to_icon_descr` | Animación al volver a casa desde una app y transiciones de página configurables |

## Lo que NO debemos copiar del original

- **Facturación / paywall / licencias** (`com.android.vending.BILLING`, `premium.paywall.*`, `LicenseStatusProvider`): mnumaster es libre y sin cuentas.
- **Telemetría y servicios de Google** (`SlFirebaseMessagingService`, `com.google.android.c2dm.permission.RECEIVE`, `READ_GSERVICES`, `datatransport`): ya bloqueados en mnumaster; cualquier mejora debe mantener el "nada sale del dispositivo sin consentimiento".
- **Plugin no oficial de Google Feed** (FAQ: *"Google never released a public API to integrate Google feed in 3rd party launchers"*): por eso nuestro panel izquierdo usa apps elegidas por el usuario y, en el futuro, RSS propio en lugar de incrustar Google Discover.
- **Subida de feeds a servidores de terceros** (`enable_feed_upload_title`): sería estrictamente opt-in y explícita si algún día se añade.

## Nota técnica

El APK está ofuscado con R8 (19.748 clases, nombres `A0`, `mj1`, `sp6`), así que las mejoras se reconstruyen desde el comportamiento observado, los recursos decodificados y las clases conservadas, no copiando código. Todo nuevo dato sigue guardándose en el núcleo Rust + SQLite y respetando el idioma del sistema y la privacidad por defecto.
