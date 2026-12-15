# EVOLVE · Panel de escritorio

Proyecto Windows Forms para .NET 8. Abrir `escritorio/Evolve.sln` en Visual Studio 2022 o posterior.

## Requisitos
- Windows 10/11.
- .NET 8 SDK.
- API Flask iniciada en `http://localhost:8000` (prefijo `/api/v1`). Para otra dirección, define la variable de entorno `EVOLVE_API_URL`.

## Ejecutar
```powershell
dotnet restore .\escritorio\Evolve.sln
dotnet run --project .\escritorio\Evolve.Escritorio
dotnet test .\escritorio\Evolve.sln
```

La URL base de la API está centralizada en `Api/EvolveClient.cs`.

## T14/T15
- Plantilla WinForms, sidebar 248 px, topbar, login/logout, menú por permisos.

## T16 · Dashboard (RF-27)
- Vista **Inicio** con resumen, agenda y carga del equipo (`DashboardView`).

## T17 · Pedidos (RF-28 a RF-32, RF-34)
- **Lista** (`Vistas/Pedidos/PedidosControl`): pestañas por estado (Solicitudes nuevas por defecto), búsqueda y doble clic para detalle.
- **Detalle** (`DetallePedidoForm`):
  - Aceptar solicitud (`POST …/accept`) y rechazar con motivo (`POST …/reject`).
  - Preparar presupuesto (`PresupuestoForm`) → `PUT …/quote` y opcionalmente `POST …/quote/send`.
  - Asignar responsable (`PUT …/assignee`) con empleados disponibles.
  - Cambiar estado solo a transiciones permitidas (`PATCH …/status`).
- **Empleado (RF-34):** la API filtra por responsable; el listado ya lo respeta.
- **Dominio** `EstadoPedidoUi`: etiquetas, colores y transiciones de UI (las reglas reales están en la API).
- Tests xUnit de `EstadoPedidoUi`.

### Flujo de estados según el spec (RF-29 / RF-14 / RF-32)
1. Cliente envía pedido → **`solicitado`** (pestaña «Solicitudes nuevas»).
2. Taller **marca viable** (`POST …/accept`) → sigue en **`solicitado`**; listo para presupuestar (historial).
3. Taller **rechaza** (`POST …/reject`) → **`rechazado`** (con motivo; el cliente puede reabrir, RF-40).
4. Taller **envía presupuesto** (`PUT …/quote` + `POST …/quote/send`) → **`presupuestado`**.
5. Cliente acepta el presupuesto en el móvil → **`aceptado`** (RF-14; no lo pone el panel).
6. Taller avanza con `PATCH …/status`: `aceptado → programado → en_proceso ⇄ esperando_piezas → listo → entregado`.

La pestaña «Solicitudes nuevas» lista todos los `solicitado` (incluye las ya marcadas como viables hasta que se envía el presupuesto).

## T18 · Calendario (RF-33, LC-03)
- Vista **Calendario** (`Vistas/Calendario/CalendarioControl`):
  - Navegación por semanas, filtro por empleado y búsqueda de cliente/matrícula.
  - Lista de citas (`GET /admin/calendar`) con tipo, empleado, pedido, cliente y vehículo.
  - Alta y edición/movimiento (`EventoForm`) → `POST/PATCH /admin/calendar/events`.
  - Comprobación de solape previa (`GET /admin/calendar/check`); al guardar, la API responde `SLOT_TAKEN` (409) si hay conflicto.
  - Cancelación de cita (`DELETE /admin/calendar/events/{id}` → estado `cancelada`).
  - Panel inferior con **pedidos fuera de plazo** (entrega estimada superada y no entregados).
- Cliente API ampliado con métodos y DTOs de calendario en `Api/EvolveClient.cs`.

## T19 · Equipo y cuentas (RF-35, RF-36)
- **Equipo** (`Vistas/Equipo/`):
  - Listado con filtro de disponibilidad, carga y pedidos activos.
  - Alta de empleado (puesto, especialidad, capacidad, rol staff, contraseña temporal).
  - Edición de puesto/especialidad/capacidad/rol y cambio de disponibilidad.
  - Baja con control `EMPLOYEE_HAS_ORDERS` si tiene pedidos activos.
- **Cuentas** (`Vistas/Cuentas/`):
  - Listado con filtros por rol, activo y búsqueda.
  - Crear/editar cuenta y asignar rol (`admin`, `jefe_taller`, `empleado`, `cliente`).
  - Activar/desactivar, restablecer contraseña temporal y eliminar.
  - La API bloquea `LAST_ADMIN` y `SELF_DELETE`.
- Cliente API ampliado en `Api/EvolveClient.cs`. Puestos de seed en `Dominio/PuestosCatalogo.cs`.

## T20 · Almacén y compras (RF-37, LC-09)
- Vista **Almacén** (`Vistas/Almacen/AlmacenControl`) con pestañas **Piezas** y **Compras**.
- Resumen KPI: referencias, stock bajo/crítico y compras en camino (`GET /admin/warehouse/summary`).
- **Piezas:** listado con filtro por estado de stock y categoría; alta/edición; **ajuste de stock** solo por movimiento (`PATCH …/stock` con motivo); historial de movimientos.
- **Compras:** listado, alta a proveedor, **recibir** (resto pendiente) y cancelar.
  - Segunda recepción → `ALREADY_RECEIVED` (el stock no se duplica).
- Cliente API ampliado; categorías de seed en `Dominio/CategoriasPiezaCatalogo.cs`.

## T21 · Informes y configuración (RF-38, RF-39)
- **Informes** (`Vistas/Informes/InformesControl`):
  - Métricas de los últimos 6 meses (`GET /admin/reports/stats`).
  - Generar informe CSV (rendimiento, facturación, almacén, valoraciones) → `POST /admin/reports`.
  - Listar, **descargar** CSV al disco y eliminar informes.
- **Configuración** (`Vistas/Configuracion/ConfiguracionControl`):
  - General, negocio, avisos automáticos, **IA** y matriz de permisos por rol.
  - API ampliada con `GET/PUT /admin/settings/ai` (antes solo existía el ajuste en BD).
