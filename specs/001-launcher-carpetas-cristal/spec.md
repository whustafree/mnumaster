# Feature Specification: mnumaster — Launcher con carpetas automáticas y efecto cristal

**Feature Branch**: `001-launcher-carpetas-cristal`

**Created**: 2026-12-30

**Status**: Draft

**Input**: Launcher de Android que organiza las apps en carpetas automáticas por tipo, con efecto cristal, que supere a Smart Launcher Pro en organización y que tenga mayor interacción con IA.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Carpetas automáticas por tipo (Priority: P1)

Al instalar o revisar apps, el launcher las agrupa solo en carpetas por tipo (Comunicación, Redes sociales, Fotos y vídeo, Juegos, Productividad, Compras, Finanzas, Salud, Viajes, Herramientas del sistema, etc.). El usuario no tiene que crear carpetas a mano para empezar.

**Why this priority**: es la mejora principal frente a Smart Launcher Pro, que no ordena bien las apps en carpetas.

**Independent Test**: instalar cinco apps de tipos distintos en un dispositivo limpio y comprobar que aparecen en sus carpetas sin intervención.

**Acceptance Scenarios**:

1. **Given** un dispositivo con apps sin ordenar, **When** el launcher termina de analizarlas, **Then** cada app aparece en una carpeta de su tipo y las apps sin tipo claro quedan en "Otras".
2. **Given** una app nueva instalada, **When** se completa la instalación, **Then** se asigna a su carpeta automáticamente en menos de 2 segundos.
3. **Given** una app asignada a una carpeta, **When** el usuario la mueve a otra carpeta, **Then** la nueva asignación se mantiene y no vuelve a moverse sola en actualizaciones posteriores.

---

### User Story 2 - Carpeta con efecto cristal (Priority: P1)

Al tocar una carpeta, se abre un panel translúcido con desenfoque del fondo, con el mismo estilo visual que el menú de apps. Dentro se ven las apps de la carpeta.

**Why this priority**: es el aspecto visual que define el producto.

**Independent Test**: abrir una carpeta en un dispositivo con Android 14 y uno con Android 17 y comparar que el desenfoque y el borde se ven igual.

**Acceptance Scenarios**:

1. **Given** una carpeta con apps, **When** el usuario la toca, **Then** se abre un panel de cristal con desenfoque del fondo y un borde de luz.
2. **Given** el menú de apps en efecto cristal, **When** el usuario abre una carpeta, **Then** el estilo de cristal es el mismo que el del menú.
3. **Given** un dispositivo con Android 14 a 17, **When** se abre una carpeta, **Then** el desenfoque se muestra sin errores.

---

### User Story 3 - Temas de cristal con colores personalizables (Priority: P2)

El usuario elige el color del cristal (tinte, opacidad, color del borde y del texto) y ve una vista previa antes de aplicarlo. Puede guardar temas propios y elegir uno para todo el launcher.

**Why this priority**: es lo que pidió el usuario para personalizar el cristal.

**Independent Test**: crear un tema nuevo con un tinte azul y comprobar que la carpeta y el menú cambian al aplicarlo.

**Acceptance Scenarios**:

1. **Given** el selector de temas, **When** el usuario cambia el tinte, **Then** la vista previa se actualiza al instante.
2. **Given** un tema guardado, **When** el usuario lo aplica, **Then** carpetas, menú y cajones usan los mismos colores.
3. **Given** un color de texto poco legible sobre el cristal, **When** el usuario lo elige, **Then** el launcher avisa y sugiere un color con contraste suficiente.

---

### User Story 4 - Mejoras frente a Smart Launcher Pro (Priority: P2)

Se implementan las funciones de Smart Launcher Pro y mejoras propias: arrastrar apps entre carpetas, búsqueda rápida, gestos configurables, ocultar apps, cajón de apps con filtros, y copias de seguridad de la organización.

**Why this priority**: cubre lo que el usuario ya conoce y valora de Smart Launcher Pro.

**Independent Test**: por cada función, comprobar en un dispositivo que se puede usar desde el menú principal sin configuración extra.

**Acceptance Scenarios**:

1. **Given** una app dentro de una carpeta, **When** el usuario la arrastra a otra carpeta, **Then** queda en la nueva carpeta y el cambio se guarda.
2. **Given** el cajón de apps, **When** el usuario escribe parte del nombre, **Then** las coincidencias aparecen en menos de 200 ms.
3. **Given** una copia de seguridad, **When** el usuario la restaura en otro dispositivo, **Then** las carpetas y temas vuelven tal como estaban.

---

### User Story 5 - Interacción con IA (Priority: P2)

El usuario puede pedir al launcher que organice o busque apps con lenguaje natural (por ejemplo, "pon mis apps de estudio juntas" o "crea una carpeta para viajes"). Las sugerencias de carpeta se explican y el usuario las acepta o rechaza.

**Why this priority**: es la diferencia de mayor interacción con IA que pidió el usuario.

**Independent Test**: escribir "crea una carpeta para viajes" y comprobar que se propone una carpeta con las apps de viaje instaladas, que el usuario puede aceptar o rechazar.

**Acceptance Scenarios**:

1. **Given** el campo de búsqueda con IA, **When** el usuario escribe una orden en lenguaje natural, **Then** se muestra una propuesta antes de cambiar nada.
2. **Given** una propuesta de carpeta, **When** el usuario la rechaza, **Then** no se cambia ninguna app.
3. **Given** una app sin tipo claro, **When** el launcher la analiza, **Then** sugiere una carpeta con una explicación corta.

---

### Edge Cases

- ¿Qué pasa si una app no tiene un tipo claro o tiene nombre en otro idioma? Se coloca en "Otras" y se sugiere carpeta con explicación.
- ¿Qué pasa si el dispositivo está sin conexión? Todas las funciones de carpetas, temas y búsqueda siguen funcionando; solo las funciones de IA que necesiten nube quedan desactivadas.
- ¿Qué pasa si el dispositivo no soporta desenfoque? (Todas las versiones soportadas lo tienen, pero si un fabricante lo desactiva) se muestra un fondo translúcido sin desenfoque y se avisa al usuario.
- ¿Qué pasa si el usuario instala más de 300 apps? Las listas siguen fluidas y el análisis de tipos se hace en segundo plano.
- ¿Qué pasa si una app se desinstala dentro de una carpeta? Se quita de la carpeta y, si la carpeta queda vacía, se elimina.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE agrupar automáticamente las apps instaladas en carpetas por tipo.
- **FR-002**: El sistema DEBE asignar una app nueva a su carpeta al terminar la instalación.
- **FR-003**: El usuario DEBE poder mover apps entre carpetas, y esa asignación manual MUST prevalecer sobre la automática.
- **FR-004**: Las carpetas DEBEN abrirse como panel de cristal con desenfoque y borde de luz, con el mismo estilo que el menú de apps.
- **FR-005**: El usuario DEBE poder crear temas de cristal con tinte, opacidad, color de borde y color de texto, y ver una vista previa antes de aplicarlos.
- **FR-006**: El sistema DEBE avisar cuando el color de texto no tiene contraste suficiente sobre el cristal y sugerir una alternativa.
- **FR-007**: El sistema DEBE ofrecer búsqueda rápida de apps.
- **FR-008**: El sistema DEBE permitir ocultar apps.
- **FR-009**: El sistema DEBE permitir configurar gestos.
- **FR-010**: El sistema DEBE crear copias de seguridad de carpetas, temas y ajustes, y restaurarlas.
- **FR-011**: El sistema DEBE aceptar órdenes en lenguaje natural para organizar o buscar apps, y mostrar una propuesta que el usuario debe confirmar antes de aplicarla.
- **FR-012**: El sistema DEBE soportar Android 14 (API 34), 15 (API 35), 16 (API 36) y 17 (API 37).
- **FR-013**: El sistema NO DEBE enviar la lista de apps ni las carpetas del usuario a ningún servidor. La IA funciona en dos niveles: (1) modelo en el dispositivo cuando el teléfono lo soporta (Gemini Nano vía AICore); (2) motor de reglas local (palabras clave y categorías de Android) en todos los demás casos. Un servicio en la nube queda desactivado por defecto y solo se activa si el usuario lo enciende, mostrando antes de cada envío qué datos saldrán.
- **FR-014**: El sistema DEBE funcionar sin conexión en todas las funciones excepto las de IA que requieran nube.
- **FR-015**: El núcleo de categorías, ordenación, búsqueda y copias de seguridad DEBE estar escrito en Rust.

### Key Entities *(include if feature involves data)*

- **App**: aplicación instalada; nombre, paquete, icono, tipo sugerido y tipo asignado a mano (si existe).
- **Carpeta**: agrupación de apps; nombre, tipo, orden y origen (automática o manual).
- **Tema de cristal**: nombre, tinte, opacidad, color de borde, color de texto y si es el tema activo.
- **Propuesta de IA**: orden del usuario, cambios sugeridos y estado (pendiente, aceptada, rechazada).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 90% de las apps instaladas en un dispositivo de prueba quedan en una carpeta con tipo correcto sin intervención del usuario.
- **SC-002**: Abrir una carpeta tarda menos de 300 ms en un dispositivo de gama media.
- **SC-003**: Un usuario crea un tema de cristal nuevo y lo aplica en menos de 1 minuto.
- **SC-004**: La búsqueda de apps muestra resultados en menos de 200 ms con 300 apps instaladas.
- **SC-005**: Las funciones de carpetas, temas y búsqueda funcionan sin conexión en el 100% de los casos.

## Assumptions

- Los usuarios tienen un dispositivo con Android 14 o superior.
- Las funciones de IA en la primera versión son sugerencias y órdenes con confirmación; ninguna cambia las apps sin que el usuario la acepte.
- La detección de tipo usa el nombre del paquete, la categoría que Android declara para la app y una lista de palabras clave; no lee el contenido de las apps.
- Los widgets, los temas de iconos de terceros y el cambio de la pantalla de inicio en varias páginas quedan fuera de la primera versión.
- Publicación en Google Play queda para después de la primera versión.
