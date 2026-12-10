# Tareas: MVP de Pedidos del Taller ("EVOLVE")

Responsables: **P1 (Saul)** = app móvil · **P2 (Iker)** = panel de escritorio · **P3 (Dan)** = API, BD e IA

## Base común (P3) — hecho
- [x] **T1: Esquema de base de datos v3**
  - **RF cubierto:** RNF-03, RNF-04, LC-03, LC-09
  - **Descripción:** `sql/evolve_bbdd.sql` con 37 tablas, 4 vistas, triggers de no solape y de stock, y datos de prueba (contraseña `Evolve2026!`). ERD en Lucidchart.
  - **Hecho cuando:** El script carga en MariaDB 10.4 (XAMPP) y MySQL 8 sin errores. ✔ Probado el 25/11/2026.

- [x] **T2: API REST en Flask**
  - **RF cubierto:** RF-01 a RF-39 (lado servidor), RNF-03, RNF-09
  - **Descripción:** 133 endpoints bajo `/api/v1`, JWT + refresh token, permisos por rol, franjas, presupuestos, pagos simulados, stock, calendario, informes CSV y ajustes.
  - **Hecho cuando:** `pytest` pasa (35 tests) y la colección de Postman pasa 133/133 con la BD recién cargada. ✔

- [x] **T3: Worker de IA y proveedor demo/Gemini**
  - **RF cubierto:** RF-21 a RF-25, RNF-08, RNF-09
  - **Descripción:** Cola `trabajos_ia`, worker (`flask --app run ai-worker`), proveedor `demo` sin red y proveedor `gemini` con respuestas simuladas en los tests.
  - **Hecho cuando:** Los tests de diseños 360 pasan con el worker. ✔

- [ ] **T4: Probar Gemini con una clave real**
  - **RF cubierto:** RF-21, RF-22
  - **Descripción:** Poner `AI_PROVIDER=gemini` y una clave del nivel gratuito, ajustar los prompts para que la pieza quede en su sitio y las 8 vistas sean coherentes. Poner límite de gasto.
  - **Hecho cuando:** Un pedido de prueba con 4 fotos genera las 8 vistas sin error y el gasto queda dentro de `gasto_maximo_mensual_usd`.

- [ ] **T4b: Ajustes de las decisiones del 03/12/2026**
  - **RF cubierto:** RF-07, RF-17, RF-40, LC-10
  - **Descripción:** Subir `MAX_UPLOAD_MB` a 10 en `config.py` y `.env.example`. Nuevo endpoint `POST /orders/{id}/reopen` (rol `cliente`, transición `rechazado → borrador`, historial, limpia `motivo_rechazo_taller`) con su test y su petición en Postman.
  - **Hecho cuando:** `pytest` y Postman pasan con el endpoint nuevo y una foto de 10 MB se sube sin error.

- [ ] **T4d: Guardar la solicitud aceptada por el taller**
  - **RF cubierto:** RF-28, RF-29, RF-40
  - **Descripción:** Columna `pedidos.aceptado_por_taller_en` en `sql/evolve_bbdd.sql`. `POST /admin/orders/{id}/accept` la rellena (`ALREADY_ACCEPTED` si ya estaba), los pedidos la devuelven, `GET /admin/orders` filtra con `aceptada`, el resumen solo cuenta como nuevas las no aceptadas y reabrir la limpia. Avisar al equipo del cambio de esquema.
  - **Hecho cuando:** `pytest` pasa con los tests de aceptar, filtrar y reabrir, y Postman pasa con la BD recién cargada.

- [ ] **T4c (Todos): Corregir el texto de valoración en Figma**
  - **RF cubierto:** RF-17
  - **Hecho cuando:** La nota de Figma dice que se valora al estar el pedido Finalizado (`entregado`).

## App móvil (P1)
- [x] **T5: Proyecto Android, cliente de la API y sesión**
  - **RF cubierto:** RF-04, LC-08, RNF-06
  - **Descripción:** Proyecto en `movil/`, `EvolveApi` (Retrofit), `AuthInterceptor` con renovación del token, URL del servidor en `local.properties`, tema oscuro y tipografías de Figma, `strings.xml` en español (spec 002).
  - **Hecho cuando:** La app arranca, llama a `GET /services` y el test de `AuthInterceptor` pasa.

- [x] **T6: Login, registro y recuperar contraseña**
  - **RF cubierto:** RF-01, RF-02, RF-03, RNF-05
  - **Hecho cuando:** Se crea una cuenta, se inicia sesión y se ven los errores `EMAIL_EXISTS`, `INVALID_CREDENTIALS` y de contraseña en su campo.

- [x] **T7: Inicio, barra inferior y notificaciones**
  - **RF cubierto:** RF-05, RF-18
  - **Hecho cuando:** Se ven saludo, tarjeta clicable del último pedido, botón "Iniciar nuevo pedido", campana con no leídas, y las 4 secciones navegan.
  - **Pendiente en otras tareas:** la tarjeta y "Ver pedido" llevan de momento a Mis reservas (el detalle es T11); "Iniciar nuevo pedido" y Estudio IA avisan "Disponible próximamente" (T8 y T10); Reservas, Perfil y Evolve son provisionales (T11 y T13).

- [x] **T8: Nuevo pedido – pasos 1 y 2 (vehículo y fotos)**
  - **RF cubierto:** RF-06, RF-07, RNF-05
  - **Hecho cuando:** La validación salta al pulsar Continuar con el foco en el primer error, `PLATE_EXISTS` se muestra en la matrícula, se suben hasta 5 fotos de hasta 10 MB sin comprimir, se pueden quitar y una de más de 10 MB muestra el error.
  - **Hecha el 14/12/2026 con TDD** (decisiones en `spec.md`, "Decisiones cerradas (14/12/2026, T8)"). Probada en el emulador contra la API.
  - **Pendiente en otras tareas:** "Continuar" del paso 2 avisa "Disponible próximamente" hasta la T9. Cada vez que se abre el asistente y se continúa el paso 1 se crea un borrador nuevo; retomar un borrador ya empezado queda para el detalle de pedidos (T11).

- [x] **T9: Nuevo pedido – pasos 3 y 4, confirmación y éxito**
  - **RF cubierto:** RF-08, RF-09, RF-10, LC-01, LC-02, LC-03, RNF-01
  - **Hecho cuando:** No se continúa sin modificación, se eligen franjas libres, el botón Enviar se deshabilita al enviar, `SLOT_TAKEN` vuelve a la elección de franja y un fallo de red mantiene el diálogo.
  - **Hecho el 14/12/2026 (TDD):** 85 tests unitarios en verde y lint sin errores. Probado en el emulador contra la API: el error sin modificación, el detalle y la foto de referencia por tipo (las de más de 10 MB se rechazan en el móvil, y al desmarcar un tipo se borra su referencia), el PATCH del borrador, el calendario con solo los días libres, las horas ocupadas deshabilitadas, `SLOT_TAKEN` (cierra el diálogo, avisa junto a las horas y las recarga), el fallo de red (el diálogo sigue abierto), Enviar deshabilitado mientras se envía (con un proxy lento) y la pantalla de éxito → Mis reservas.
  - **Pendiente en otras tareas:** "Previsualizar con IA" avisa "Disponible próximamente" hasta la T10. La pieza del almacén sigue en `[NECESITA ACLARACIÓN]`.

- [x] **T10: Estudio IA y visor 360º**
  - **RF cubierto:** RF-21 a RF-25, LC-06
  - **Hecho cuando:** Con el proveedor `demo` se genera un diseño, se ven los estados generando / error / sin fotos, el visor gira con 8 fotogramas, se vuelve a una versión anterior y "Usar en pedido" guarda la versión aprobada.
  - **Hecho el 15/12/2026 (sin TDD, por la entrega):** probado en el emulador con el proveedor `demo`: se genera un diseño, se ve «Generando…» y los errores (sin fotos, límite diario), el visor gira con 8 fotogramas (arrastrando o con la barra), se vuelve a una versión anterior y «Usar en el pedido» guarda la versión, que se envía con la solicitud (`version_aprobada_id` del submit: el PATCH de la API no la admite).

- [x] **T11: Mis reservas, detalle y estado**
  - **RF cubierto:** RF-11, RF-12, RF-13
  - **Hecho cuando:** El cliente ve solo sus pedidos, los chips filtran, cada estado tiene su etiqueta y tono (test de `EstadoPedidoUi`) y el refresco muestra los cambios hechos en el panel.
  - **Hecho el 15/12/2026 (sin TDD):** lista con chips Todas / En curso / Finalizadas (filtro `estado` de la API), StatusTag por estado (`EstadoPedidoUi`, ya con test), detalle con resumen e historial, y deslizar para refrescar (también al volver a la pantalla).

- [x] **T12: Presupuesto, cancelar, reabrir, pago simulado y valoración**
  - **RF cubierto:** RF-14, RF-15, RF-16, RF-17, RF-40, LC-04, LC-07, LC-10, LC-11
  - **Hecho cuando:** Se acepta o rechaza el presupuesto, se cancela solo en los estados permitidos, un pedido rechazado se reabre, se edita y se vuelve a enviar, se paga en uno o varios pagos sin pasar de lo pendiente y se valora una vez un pedido entregado (no en Listo para recoger).
  - **Hecho el 15/12/2026 (sin TDD):** probado con alex@correo.test: aceptar presupuesto, rechazarlo (el pedido vuelve a `solicitado`), pago simulado en dos pagos (50 € + resto) sin pasar de lo pendiente, valoración de un pedido entregado (5 estrellas, una vez) y reabrir un pedido rechazado (pasa a `borrador` y abre el asistente en el paso 2). Cancelar se ofrece solo en los estados que admite la API.

- [x] **T13: Perfil y sección Evolve**
  - **RF cubierto:** RF-19, RF-20
  - **Hecho cuando:** Se editan los datos y el avatar, se cambia la contraseña (`WRONG_PASSWORD` si la actual no coincide), se cierra sesión y se ve la info del taller con "Cómo llegar".
  - **Hecho el 15/12/2026 (sin TDD):** perfil con datos, avatar, cambio de contraseña (`WRONG_PASSWORD` en el campo, probado) y cerrar sesión; sección Evolve con los datos de `GET /workshop`, «Cómo llegar» (mapa del móvil u OpenStreetMap), llamar y email.

## Panel de escritorio (P2)
- [ ] **T14: Proyecto C# y plantilla base**
  - **RF cubierto:** RNF-06
  - **Descripción:** Crear la solución `escritorio/` (.NET 8, Windows Forms) con el proyecto de tests xUnit, `EvolveClient`, el layout base (Sidebar, Topbar, PageHeader) y los colores y tipografías Desktop de Figma. Textos desde `Strings.resx` (spec 002).
  - **Hecho cuando:** El panel abre la plantilla base a 1280 px y se conecta a la API.

- [ ] **T15: Login y menú por permisos**
  - **RF cubierto:** RF-26
  - **Hecho cuando:** Cada rol ve solo sus módulos (test de `MenuPorPermisos`) y un cliente no puede entrar.

- [ ] **T16: Dashboard**
  - **RF cubierto:** RF-27
  - **Hecho cuando:** Se ven resumen, agenda y carga del equipo con los datos de prueba.

- [ ] **T17: Pedidos, solicitudes, presupuesto y estados**
  - **RF cubierto:** RF-28 a RF-32, RF-34, LC-04, LC-05
  - **Hecho cuando:** Una solicitud del móvil aparece en "Solicitudes nuevas", se acepta o rechaza con motivo, se envía un presupuesto, se asigna responsable y se avanza el estado solo en el orden permitido. Un empleado solo ve sus pedidos.

- [ ] **T18: Calendario**
  - **RF cubierto:** RF-33, LC-03
  - **Hecho cuando:** Se crean y mueven eventos, un solape muestra `SLOT_TAKEN` y se marcan los pedidos fuera de plazo.

- [ ] **T19: Equipo y cuentas**
  - **RF cubierto:** RF-35, RF-36
  - **Hecho cuando:** Se dan de alta y de baja empleados, se cambian roles y no se puede dejar el taller sin administrador (`LAST_ADMIN`).

- [ ] **T20: Almacén y compras**
  - **RF cubierto:** RF-37, LC-09
  - **Hecho cuando:** El stock cambia solo por movimientos, sale el aviso de stock bajo y una compra se recibe una sola vez.

- [ ] **T21: Informes y configuración**
  - **RF cubierto:** RF-38, RF-39
  - **Hecho cuando:** Se descarga un informe CSV y se guardan ajustes generales, de negocio, avisos, permisos e IA.

## Cierre
- [ ] **T22 (Todos): Prueba de integración del flujo completo**
  - **RF cubierto:** Criterios de finalización (sección 8 del spec)
  - **Hecho cuando:** El flujo registro → pedido en 4 pasos con diseño IA → aceptar → presupuesto → aceptar presupuesto → asignar y programar → En proceso → Listo → Entregado → pago y valoración funciona entre móvil y panel, en los tres idiomas, y todas las pruebas pasan.
