# Estado del proyecto (actualizado el 10/12/2026)

Este fichero resume lo hablado fuera de los specs. Lo que manda son la constitución y los specs; esto solo es contexto.

## Qué está hecho
- **Documentos SDD:** constitución, spec 001 (pedidos, RF-01 a RF-40) y spec 002 (multiidioma, RF-I01 a RF-I13), con plan y tareas. Son la especificación; el código de las apps aún no existe.
- **Base de datos y API:** esquema v3 (`evolve-api/sql/evolve_bbdd.sql`) y API Flask con 133 endpoints. Revisada el 10/12/2026: no había cambiado desde el 01/12 (solo el arreglo de MariaDB 10.4 en el worker, ya incluido). `pytest` en verde. Tareas T1, T2 y T3 hechas.
- **Frontend:** sin empezar. No existen todavía `movil/` ni `escritorio/` (tareas T5–T21 y TI6–TI9 pendientes).

## Decisiones cerradas
**03/12/2026**
- Fotos de hasta 10 MB (`MAX_UPLOAD_MB=10`), sin comprimir en el móvil.
- Solo se valoran pedidos `entregado` (hay que corregir la nota de Figma, tarea T4c).
- Un pedido `rechazado` se puede reabrir: `rechazado → borrador → solicitado`, con historial (RF-40).
- Idiomas: español (principal y respaldo), inglés y catalán.

**10/12/2026**
- **Panel de escritorio:** C# (.NET 8) con **Windows Forms** (confirmado).
- **Repositorio:** uno solo, el de GitHub `evolve`, con esta estructura:
  ```
  evolve/
  ├── evolve-api/     backend (Flask)
  ├── movil/          frontend Android (Java)
  ├── escritorio/     frontend Windows Forms (C#)
  ├── SDD/
  └── scripts/
  ```
- **Diseño (Figma Make, fichero `QuapBoxv0a8Z96ZKJVlILq`):**
  - App móvil: https://www.figma.com/make/QuapBoxv0a8Z96ZKJVlILq/Dise%C3%B1o-de-aplicaci%C3%B3n-m%C3%B3vil?p=f&t=OSDKBjZQTOvlOgib-0
  - Escritorio: https://www.figma.com/make/QuapBoxv0a8Z96ZKJVlILq/Dise%C3%B1o-de-aplicaci%C3%B3n-m%C3%B3vil?t=IzsqrAMJYDtG9kGw-1

## Forma de trabajar del equipo (Grupo 3: Dan, Saul, Iker)
- Claude Code solo está en el ordenador de Dan. Dan pide a Claude la parte de una persona (por ejemplo, "haz la parte de Iker") y Claude la hace **en local**, sin commits ni push.
- Dan pasa a esa persona la carpeta del proyecto entera en un zip, con su parte hecha. Ella la descomprime y la sube a su rama del repositorio `evolve`.
- Al zip no van `.git`, `evolve-api/.env` (tiene la contraseña de la base de datos) ni `evolve-api/.venv`. Cada uno tiene su `.env` a partir de `.env.example`.
- Claude explica cada cambio antes de hacerlo y espera permiso (constitución, principio 10). Al terminar, dice qué ficheros han cambiado.
- Commits en español con la tarea, por ejemplo: `feat(api): reabrir pedido rechazado (T4b, RF-40)`.
- `scripts/turno.ps1` y el hook `prepare-commit-msg` quedan para quien haga commits desde este ordenador (antes hay que rellenar los datos de `turno.ps1`).

## Siguiente paso
1. **T4b (API), hecha en local el 10/12/2026, falta probar Postman:**
   - `MAX_UPLOAD_MB=10` en `config.py`, `.env.example` y el `.env` de Dan.
   - Nuevo `POST /orders/{id}/reopen`.
   - 2 tests nuevos: `pytest` pasa con 37 tests.
   - Petición "Reabrir pedido rechazado (cliente)" en Postman, carpeta E3 (la colección tiene ahora 134 peticiones).
   - Para marcarla `[x]` falta pasar la colección contra MySQL. Ojo: "4 · Enviar solicitud y reservar franja" usa la franja fija `2026-12-03T09:00`, que ya ha pasado, y fallará (400) hasta que se cambie por una fecha futura.
2. **TI1 (BD común, avisar a los tres):** `usuarios.idioma` y tabla `traducciones_catalogo` en `sql/evolve_bbdd.sql` y `tests/sqlite_schema.py`.
3. **TI2–TI5 (API):** módulo `app/i18n`, errores según `Accept-Language`, idioma en registro, perfil y `/auth/me`, catálogo, notificaciones y correos traducidos, Postman con `Accept-Language`.
4. Después: móvil (T5–T13, TI6–TI8) y panel WinForms (T14–T21, TI9).

## Preguntas abiertas
- **Solicitud aceptada por el taller (RF-28, RF-29):** `POST /admin/orders/{id}/accept` deja el pedido en `solicitado` y solo lo apunta en el historial; no se guarda en ningún campo. El panel no puede separar "Solicitudes nuevas" de "Aceptadas, preparando presupuesto". Hay que decidir cómo guardarlo antes de la T17.
- **Textos en inglés y catalán:** la IA los propone con el glosario de `specs/002-multiidioma/plan.md` y el equipo los revisa. Confirmar.


## Trabajo local T14/T15 (14/12/2026)
- Se ha creado `escritorio/` con solución .NET 8 WinForms, plantilla de login, shell, sidebar de 248 px, topbar y campana.
- Login/logout conectados a la API; el menú consume `GET /admin/me/permissions` y filtra módulos por `puede_ver`.
- Se ha añadido `GET /api/v1/admin/me/permissions`, tests pytest y petición Postman en E1.
- Tema provisional centralizado en `escritorio/Evolve.Escritorio/Tema/Colores.cs`; Inter si está instalada y Segoe UI como fallback.
- **Pendiente de validación local:** no hay .NET SDK ni dependencias Flask instaladas en este entorno; no se han podido ejecutar `dotnet test` ni `pytest`. La lectura del fichero Figma tampoco ha sido posible desde este entorno.


## Trabajo local T16 (14/12/2026)
- Dashboard WinForms conectado a `GET /admin/dashboard/summary`, `GET /admin/dashboard/agenda` y `GET /admin/dashboard/team-load`.
- Muestra métricas de pedidos, actividad del taller, alertas de stock y completados del mes; agenda diaria y carga por empleado.
- Cada bloque se consulta únicamente si el usuario tiene permiso de lectura para el módulo correspondiente.
- La carga de datos y los errores de cada sección se muestran en el propio dashboard.
- **Pendiente de validación local:** no hay .NET SDK ni dependencias Flask instaladas en este entorno; no se han podido ejecutar `dotnet test` ni probar la conexión real contra la API.

## Trabajo local T17 (14/12/2026)
- **Pedidos (RF-28 a RF-32, RF-34)** en `escritorio/Evolve.Escritorio/Vistas/Pedidos/`.
  - Lista con pestañas por estado (por defecto "Solicitudes nuevas").
  - Detalle: aceptar/rechazar, presupuesto (guardar + enviar), asignar responsable, cambiar estado.
  - `Dominio/EstadoPedidoUi` + tests.
  - Cliente API ampliado con métodos tipados de pedidos, empleados y servicios.
- Ficheros nuevos: `PedidosControl.cs`, `DetallePedidoForm.cs`, `PresupuestoForm.cs`, `EstadoPedidoUi.cs`, `EstadoPedidoUiTests.cs`.
- Ficheros tocados: `Api/EvolveClient.cs`, `Vistas/ShellForm.cs`, `README-escritorio.md`, `SDD/ESTADO.md`.
- Siguiente: T18 (Calendario).

## Ajuste UI T17 (14/12/2026)
- T17 alinea UI con RF-29: el botón del panel es «Marcar viable (preparar presupuesto)» y llama a `POST …/accept` sin cambiar el estado (sigue `solicitado`).
- «aceptado» solo aparece cuando el cliente acepta el presupuesto (RF-14).
- Rechazo sí pasa a `rechazado`; envío de presupuesto a `presupuestado`.
