# EVOLVE · Panel de escritorio

Proyecto Windows Forms para .NET 8. Abrir `escritorio/Evolve.sln` en Visual Studio 2022 o posterior.

## Requisitos
- Windows 10/11.
- .NET 8 SDK.
- API Flask iniciada en `http://localhost:5000` (prefijo `/api/v1`).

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
