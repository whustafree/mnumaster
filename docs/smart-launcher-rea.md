# Análisis de Smart Launcher con REA

Referencia: APK extraído de `ginlemon.flowerfree` en el Motorola Edge 70, analizado con REA + JADX headless 0.8.0 (evidencia en `smart-launcher-apk/sl-evidence.json`, SHA-256 del APK `e0630e19…c8a304`).

## Datos observados (estático)

- Paquete: `ginlemon.flowerfree`, versión `6.6 build 033` (code 660330).
- `minSdk 24`, `targetSdk 36`, 33 permisos declarados. Claves para un launcher: `QUERY_ALL_PACKAGES`, `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `SET_WALLPAPER`, `QUERY_ALL_PACKAGES`.
- 19.748 clases DEX, ofuscadas con R8 (campos `A0`, `B0`, tipos `sp6`, `mj1`…). No hay código fuente limpio que reutilizar.
- Clases conservadas relevantes: `ginlemon.flower.HomeScreen`, `ginlemon.flower.panels.drawer.DrawerPanel`, `ginlemon.flower.panels.drawer.view.Drawer`, `ginlemon.flower.panels.drawer.category.CategoryLayout`, `ginlemon.flower.library.folder.FolderItemView`, `ginlemon.flower.library.folder.FolderRecyclerView`.

## Diseño observado en pantalla (captura del dispositivo)

1. Fondo de pantalla del sistema a pantalla completa, dibujado por la ventana del launcher (`FLAG_SHOW_WALLPAPER`), no leído como imagen por la app.
2. Reloj grande centrado arriba con fecha y texto plano, sin tarjeta.
3. Espacio libre en el medio para el fondo/widgets.
4. Grupos de apps en recuadros oscuros translúcidos con vista previa de iconos (2×2) y etiqueta de categoría debajo.
5. Fila inferior de 4 apps favoritas sin fondo.
6. Barra inferior en forma de píldora translúcida ("Smart search") que abre el cajón/búsqueda.

### Cajón (captura real + clases REA)
- Barra de búsqueda ("Buscar contactos y aplicaciones") arriba y menú ⋮ a la derecha.
- Secciones con encabezado en mayúsculas, acción "Mostrar más/menos" y divisor horizontal: "CONTACTOS" y "TODAS LAS APLICACIONES".
- Dentro de cada sección, cuadrícula de 4 columnas de iconos con etiqueta, empezando justo debajo del encabezado (sin huecos).
- Clases del cajón observadas: `DrawerPanel`, `view.Drawer`, `view.DrawerGridLayoutManager` y `panels.drawer.category.CategoryLayout`.

## Aplicado a mnumaster

- `WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER` + fondo de ventana transparente para mostrar el fondo real sin permisos.
- `QUERY_ALL_PACKAGES` y `<queries>` para ver las 155 apps lanzables (sin esto Android 17 solo devolvía 4 por visibilidad de paquetes).
- Pantalla de inicio reconstruida con esa estructura: reloj/fecha, 10 carpetas de cristal con vista previa de 4 iconos, 4 favoritos y barra Smart search.
- Mejora propia: carpetas con tinte/opacidad/borde configurables y contraste WCAG, ordenación automática por tipo con núcleo en Rust, y órdenes de IA con confirmación.

Nota: el análisis estático no observa ejecución; el diseño de la pantalla se tomó de la captura real del dispositivo.
