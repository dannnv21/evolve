# Plan Técnico: MVP de Pedidos del Taller ("EVOLVE")

## 1. Stack y Arquitectura
| Pieza | Tecnología | Responsable |
|---|---|---|
| App móvil (cliente) | Android, Java, Retrofit + Gson para la API | Persona 1 |
| Panel de escritorio (taller) | C# (.NET 8) con Windows Forms, `HttpClient` + `System.Text.Json` para la API, recursos `.resx` para los idiomas, xUnit para los tests | Persona 2 |
| API REST | Python 3.11+, Flask, Pydantic v2, PyJWT, PyMySQL (ya hecha: 133 endpoints, 35 tests) | Persona 3 |
| IA | Gemini por API REST (`gemini-2.5-flash` para el plan, `gemini-2.5-flash-image` para las vistas) con un worker en segundo plano; proveedor `demo` sin red para pruebas | Persona 3 |
| Base de datos | MySQL 8 / MariaDB 10.4+ (XAMPP), esquema v3 `sql/evolve_bbdd.sql` | Común |

```
App móvil (Android) ──┐                       ┌─► MySQL / MariaDB (esquema v3)
                      ├─► API Flask /api/v1 ──┤
Panel de escritorio ──┘         │             └─► storage/ (fotos, 360, GLB) con URLs firmadas
                                ▼
                     tabla trabajos_ia ◄── worker de IA ──► Gemini (Google AI Studio)
```
- Las apps nunca acceden a la base de datos: todo pasa por la API (Constitución 4 y 5).
- Las rutas de la API solo validan y delegan; las reglas están en `app/services/` y las comparten la app y el panel.
- Formato de error común: `{"error": {"code": "SLOT_TAKEN", "message": "…", "fields": {…}}}`. Las apps deciden qué mostrar por el `code` (no por el texto), lo que además permite traducirlo (spec 002).

## 2. Estructura de Módulos

### App móvil (Persona 1) — `movil/app/src/main/java/com/evolve/movil/`
| Clase | RF |
|---|---|
| `ui/auth/LoginActivity`, `RegistroActivity`, `RecuperarActivity`, `NuevaContrasenaActivity` (abre el enlace `evolve://reset-password`) | RF-01, RF-02, RF-03 |
| `ui/MainActivity` (BottomNav: Inicio, Reservas, Perfil, Evolve) | RF-05 |
| `ui/inicio/InicioFragment` | RF-05 |
| `ui/pedido/NuevoPedidoActivity` + `Paso1VehiculoFragment` … `Paso4FechaFragment`, `ConfirmarDialog`, `ExitoActivity` | RF-06 a RF-10 |
| `ui/ia/EstudioIaActivity`, `ui/ia/Visor360View` | RF-21 a RF-25 |
| `ui/reservas/ReservasFragment`, `DetallePedidoActivity`, `PresupuestoActivity`, `PagoActivity`, `ValoracionDialog` | RF-11 a RF-17 |
| `ui/notificaciones/NotificacionesActivity` | RF-18 |
| `ui/perfil/PerfilFragment`, `VehiculosActivity`, `CambiarPasswordActivity`, `IdiomaActivity` | RF-19, spec 002 |
| `ui/taller/TallerFragment` | RF-20 |
| `datos/api/EvolveApi` (interfaz Retrofit), `datos/api/AuthInterceptor` (Bearer + refresh) | RF-04, LC-08 |
| `datos/SesionRepository`, `PedidoRepository`, `DisenoRepository`, `VehiculoRepository` | lógica sin UI |
| `dominio/EstadoPedidoUi` (mapa estado → etiqueta + tono) | RF-12 |
| `dominio/ValidadorPedido` (año, matrícula, modificaciones) | RF-06, RF-08 |

### Panel de escritorio (Persona 2) — `escritorio/Evolve.Escritorio/` (C#, .NET 8)
| Clase | RF |
|---|---|
| `Vistas/LoginForm` | RF-26 |
| `Vistas/ShellForm` (Sidebar 248 px + Topbar + PageHeader como `UserControl`), `Servicios/MenuPorPermisos` | RF-26 |
| `Vistas/DashboardControl` | RF-27 |
| `Vistas/Pedidos/PedidosControl`, `NuevoPedidoDialog`, `DetallePedidoControl`, `PresupuestoEditor`, `PiezasPedidoDialog` | RF-28 a RF-32, RF-34 |
| `Vistas/CalendarioControl`, `NuevoEventoDialog` | RF-33 |
| `Vistas/Equipo/EquipoControl`, `NuevoEmpleadoDialog`, `PerfilEmpleadoDialog` | RF-35 |
| `Vistas/Cuentas/CuentasControl`, `CrearUsuarioDialog`, `EditarUsuarioDialog` | RF-36 |
| `Vistas/Almacen/AlmacenControl`, `DetallePiezaDialog`, compras | RF-37 |
| `Vistas/InformesControl`, `CrearInformeDialog` | RF-38 |
| `Vistas/ConfiguracionControl` (General · Datos del taller · Notificaciones · Permisos · IA · Idioma) | RF-39, spec 002 |
| `Api/EvolveClient` (HttpClient, token y renovación), `Api/ApiException` (lee `error.code`), `Sesion/Sesion` | lógica sin UI |
| `Dominio/EstadoPedidoUi` (mismo mapa estado → etiqueta + tono que el móvil) | RF-28, RF-32 |
| `Recursos/Strings.resx`, `Strings.en.resx`, `Strings.ca.resx` | spec 002 |

Proyecto de tests: `escritorio/Evolve.Escritorio.Tests/` (xUnit).

### API (Persona 3) — `evolve-api/app/` (ya implementada)
- `routes/client/`: `auth`, `profile`, `vehicles`, `orders`, `designs`, `catalog`, `notifications`, `replicas`.
- `routes/admin/`: `dashboard`, `orders`, `calendar`, `employees`, `users`, `warehouse`, `services`, `reports`, `settings`.
- `services/`: `orders`, `scheduling` (franjas), `stock`, `designs` (límite diario), `notifications`, `settings`, `accounts`, `mailer`.
- `ai/`: `providers.py` (demo, gemini), `models3d.py`, `worker.py`.
- `constants.py`: `ORDER_STATES`, `ORDER_TRANSITIONS`, `ANGLES`, `PERMISSION_MODULES`.

## 3. Endpoints por requisito (prefijo `/api/v1`)
| RF | Endpoints |
|---|---|
| RF-01 a RF-04 | `POST /auth/register`, `/auth/login`, `/auth/refresh`, `/auth/forgot-password`, `/auth/reset-password`, `/auth/logout`, `GET /auth/me` |
| RF-05 | `GET /orders?limit=1`, `GET /notifications` |
| RF-06 | `GET/POST /vehicles`, `POST /orders` (crea el borrador) |
| RF-07 | `POST /vehicles/{id}/photos` (máx. `MAX_UPLOAD_MB=10`), `DELETE /vehicles/{id}/photos/{photo_id}` |
| RF-08 | `GET /modification-types`, `GET /services`, `PATCH /orders/{id}`, `POST/DELETE /orders/{id}/references` |
| RF-09 | `GET /availability`, `GET /availability/slots` |
| RF-10 | `POST /orders/{id}/submit` (con `franja_entrada` y `version_aprobada_id`) |
| RF-11 a RF-13 | `GET /orders`, `GET /orders/{id}`, `GET /orders/{id}/timeline` |
| RF-14 | `GET /orders/{id}/quote`, `POST /orders/{id}/quote/accept`, `POST /orders/{id}/quote/reject` |
| RF-15 | `POST /orders/{id}/cancel` |
| RF-40 | `POST /orders/{id}/reopen` (añadido en la T4b) |
| RF-16 | `GET/POST /orders/{id}/payment` |
| RF-17 | `GET/POST /orders/{id}/rating` |
| RF-18 | `GET /notifications`, `PATCH /notifications/{id}/read`, `POST /notifications/read-all`, `GET/PUT /me/notification-preferences` |
| RF-19 | `GET/PATCH /me/profile`, `POST /me/avatar`, `PUT /me/password` |
| RF-20 | `GET /workshop` |
| RF-21 a RF-25 | `POST /orders/{id}/designs`, `GET /ai/jobs/{id}`, `GET /orders/{id}/designs`, `GET /designs/{id}`, `POST /designs/{id}/regenerate`, `POST /designs/{id}/frames/{angulo}/regenerate`, `POST /orders/{id}/designs/restore`, `GET /ai/usage` |
| RF-26, RF-27 | `POST /auth/login`, `GET /admin/settings/permissions`, `GET /admin/dashboard/summary`, `/agenda`, `/team-load` |
| RF-28 a RF-32, RF-34 | `GET/POST /admin/orders`, `GET/PATCH /admin/orders/{id}`, `POST …/accept`, `POST …/reject`, `PUT …/quote`, `POST …/quote/send`, `PUT …/assignee`, `PATCH …/status`, `POST/DELETE …/parts`, `GET /admin/customers` |
| RF-33 | `GET /admin/calendar`, `GET /admin/calendar/check`, `POST/PATCH/DELETE /admin/calendar/events` |
| RF-35 | `GET/POST/PATCH/DELETE /admin/employees`, `PATCH /admin/employees/{id}/availability` |
| RF-36 | `GET/POST/PATCH/DELETE /admin/users`, `PATCH …/status`, `POST …/reset-password` |
| RF-37 | `/admin/warehouse/summary`, `/admin/parts…`, `/admin/suppliers`, `/admin/purchase-orders…/receive` |
| RF-38 | `GET /admin/reports/stats`, `GET /admin/ratings`, `GET/POST/DELETE /admin/reports`, `GET …/download` |
| RF-39 | `GET/PUT /admin/settings/general`, `/business`, `/notifications`, `/permissions` |

## 4. Modelo de Datos (esquema v3, tablas principales)
- **Cuentas:** `roles`, `permisos_rol`, `usuarios` (email único, `password_hash`, borrado lógico), `tokens_usuario` (refresh y reset hasheados), `dispositivos`, `puestos`, `empleados` (disponibilidad, capacidad semanal, fecha de baja).
- **Archivos:** `archivos` (bucket, clave, MIME, bytes, sha256). El resto de tablas guarda solo `archivo_id`.
- **Vehículos:** `vehiculos` (matrícula única, año 1950–2100), `fotos_vehiculo` (8 ángulos).
- **Catálogo:** `tipos_modificacion`, `servicios`, `categorias_pieza`, `proveedores`, `piezas`.
- **Pedido:** `pedidos` (estado, progreso 0–100, versión actual y aprobada, fechas, `aceptado_por_taller_en`), `pedido_modificaciones`, `referencias_pieza`, `pedido_historial` (`visible_cliente`), `pedido_piezas`.
- **Presupuesto y pago:** `presupuestos` (número, estado, base, IVA 21 %, total), `presupuesto_lineas` (servicio / pieza / otro, importe calculado), `pagos` (método `simulado`), `valoraciones` (1–5).
- **IA:** `versiones_diseno` (árbol con `version_padre_id`, `plan_director` JSON, estado), `version_entradas`, `fotogramas_360` (8 por versión), `trabajos_ia` (cola del worker).
- **Agenda:** `citas` (entrada, trabajo, revisión, entrega) con los triggers de no solape.
- **Almacén:** `movimientos_stock` (el trigger actualiza `piezas.stock`), `compras`, `compra_lineas`.
- **Otros:** `notificaciones`, `preferencias_notificacion`, `ajustes_taller` (JSON: general, negocio, avisos_automaticos, ia), `informes`, `replicas`.
- **Vistas:** `v_pedidos`, `v_stock`, `v_carga_empleados`, `v_spin_actual`.
- **Cambio por el multiidioma:** columna `usuarios.idioma` (ver `specs/002-multiidioma/plan.md`).

Ejemplo de pedido (respuesta de `GET /orders/{id}`, resumida):
```json
{
  "id": 5,
  "codigo": "EV-0005",
  "estado": "presupuestado",
  "progreso": 0,
  "vehiculo": { "id": 3, "marca": "BMW", "modelo": "M4", "variante": "Competition", "anio": 2022, "matricula": "1234 LMN" },
  "modificaciones": [ { "tipo": "llantas", "detalle": "19 pulgadas negro mate" } ],
  "fecha_preferida": "2026-12-15",
  "entrega_estimada": null,
  "responsable": null,
  "version_aprobada_id": 12,
  "presupuesto": { "id": 4, "numero": 1, "estado": "enviado", "total": "1899.70" }
}
```

## 5. Estados del pedido y etiquetas del diseño
La API usa estos estados (`ORDER_STATES`); el diseño de Figma agrupa algunos en la misma etiqueta. El código interno nunca se traduce; la etiqueta sí (spec 002).

| Estado (BD/API) | Etiqueta en la app (es) | Tono del StatusTag |
|---|---|---|
| `borrador` | Borrador | Editing |
| `solicitado` | Esperando presupuesto | Quote |
| `presupuestado` | Presupuesto disponible | Quote |
| `aceptado`, `programado` | Pendiente | DropOff |
| `en_proceso` | En proceso | Working |
| `esperando_piezas` | En proceso · Esperando piezas | Working |
| `listo` | Listo para recoger | Ready |
| `entregado` | Finalizado | Done |
| `rechazado` | Rechazado | Danger |
| `cancelado` | Cancelado | Danger |

```
Camino principal:
borrador ─submit─► solicitado ─quote/send─► presupuestado ─quote/accept─► aceptado ─► programado ─► en_proceso ⇄ esperando_piezas ─► listo ─► entregado

Desvíos:
presupuestado ─quote/reject (cliente)─► solicitado        (el taller hace un presupuesto nuevo)
solicitado | presupuestado ─reject (taller)─► rechazado
rechazado ─reopen (cliente)─► borrador ─submit─► solicitado   (RF-40)
listo ─► en_proceso                                       (hay que retocar algo)
borrador | solicitado | presupuestado | aceptado | programado ─cancel (cliente)─► cancelado
```
Reabrir (RF-40): `rechazado → borrador` lo hace solo el cliente dueño del pedido; se anota en `pedido_historial` y se limpian `motivo_rechazo_taller` y `aceptado_por_taller_en` del pedido (el motivo queda en el historial). Las citas ya se cancelaron al rechazar.

Solicitud aceptada (RF-28, RF-29): aceptar no cambia el estado. `POST /admin/orders/{id}/accept` guarda `aceptado_por_taller_en` (409 `ALREADY_ACCEPTED` si ya estaba). Los pedidos lo devuelven en su JSON, `GET /admin/orders?aceptada=true|false` filtra por él y `solicitudes_nuevas` del resumen solo cuenta las `solicitado` sin aceptar. En el panel:
| Pestaña | Filtro |
|---|---|
| Solicitudes nuevas | `estado=solicitado&aceptada=false` |
| Aceptadas, preparando presupuesto | `estado=solicitado&aceptada=true` |

Concurrencia: cada cambio de estado se hace dentro de una transacción que bloquea el pedido (`FOR UPDATE`) y comprueba el estado actual; si ya cambió, la API responde 409 (LC-04, LC-07).

## 6. Flujo de IA (RF-21 a RF-25)
1. `POST /orders/{id}/designs` comprueba fotos y límite diario, crea la versión (`pendiente`) y un trabajo en `trabajos_ia`; responde 202 con `job_id`.
2. El worker reserva el trabajo (`UPDATE … WHERE estado = 'en_cola'`), pide a `gemini-2.5-flash` un plan con un prompt por vista y a `gemini-2.5-flash-image` las 8 vistas, guarda los fotogramas y deja la versión en `listo` (o `error`).
3. La app consulta `GET /ai/jobs/{id}` cada 2–3 s y muestra el visor 360 al terminar.
4. Pedir cambios crea una versión hija; `restore` cambia `version_actual_id` sin borrar nada.

## 7. Estrategia de Pruebas (Constitución 6)
- **API:** nuevo test de `POST /orders/{id}/reopen` (solo desde `rechazado`, solo el dueño, queda en el historial, se puede volver a enviar) y de subida de una foto de 10 MB. Ya hecho: `pytest` con SQLite en memoria: auth y permisos, flujo del pedido, `SLOT_TAKEN`, presupuestos y pagos, stock, calendario, diseños 360 con el worker, réplicas, Gemini simulado. Colección de Postman 133/133.
- **Móvil:** tests unitarios de `ValidadorPedido` (año, matrícula, modificación obligatoria), `EstadoPedidoUi` (todos los estados tienen etiqueta y tono), `AuthInterceptor` (renovación del token) y `PedidoRepository` con un servidor simulado (`MockWebServer`) para la red caída y `SLOT_TAKEN`. Tests instrumentados del botón deshabilitado al enviar.
- **Escritorio (xUnit):** tests de `MenuPorPermisos` por rol, de `EstadoPedidoUi` y de `EvolveClient` con un `HttpMessageHandler` simulado (errores `SLOT_TAKEN`, `INVALID_TRANSITION`, token caducado).
- **Integración:** el flujo de la sección 8 del spec, de principio a fin, contra la API con la BD recién cargada.

## 8. Hoja de ruta de specs
`001` pedidos (este) → `002` multiidioma (transversal, se aplica desde el principio) → `003` réplica 3D → `004` notificaciones push (FCM) e informes PDF.
