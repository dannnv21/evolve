# Especificación: MVP de Pedidos del Taller ("EVOLVE")

## 1. Contexto y Objetivo
Los talleres de modificaciones estéticas (pintura, vinilos, llantas, suspensión, kits exteriores, iluminación) llevan hoy los pedidos por teléfono o WhatsApp: los presupuestos se pierden, el cliente no sabe en qué punto está su coche y el taller no controla bien los plazos, el personal ni el stock. Además, al cliente le cuesta imaginar cómo quedará su coche antes de pagar.

Este MVP cubre el flujo completo del pedido: el cliente pide presupuesto desde el móvil en 4 pasos (pudiendo ver antes el resultado con IA en una vista 360º), el taller lo gestiona desde el panel de escritorio y el cliente ve el estado de su pedido en todo momento. La API (`/api/v1`) y la base de datos (esquema v3) ya existen; este spec define cómo deben comportarse las dos apps sobre ellas.

Referencias: diseño en Figma *Evolve · v1 · Ready for dev (Móvil + Escritorio)*, documento de Design Thinking del Grupo 3, `evolve-api/README.md` y colección de Postman (133 endpoints).

## 2. Usuarios
| Usuario (Design Thinking) | Rol en la BD (`roles.codigo`) | Dónde trabaja |
|---|---|---|
| Cliente | `cliente` | App móvil Android |
| Recepción | `jefe_taller` | Panel de escritorio |
| Trabajador / mecánico | `empleado` | Panel de escritorio (solo sus pedidos) |
| Administrador | `admin` | Panel de escritorio (todo) |

Los permisos de cada rol en el panel salen de la tabla `permisos_rol` (módulos: pedidos, calendario, almacén, cuentas, equipo, informes, configuración) y se pueden cambiar desde Configuración.

## 3. Historias de Usuario
- **HU-01:** Como cliente, quiero crear una cuenta e iniciar sesión para tener mis pedidos en un solo sitio.
- **HU-02:** Como cliente, quiero pedir presupuesto en pocos pasos (vehículo, fotos, modificaciones y fecha) para no depender de llamadas ni WhatsApp.
- **HU-03:** Como cliente, quiero ver con IA cómo quedaría mi coche en 360º antes de decidir, y volver a una versión anterior si la nueva no me convence.
- **HU-04:** Como cliente, quiero ver el estado de mi pedido en todo momento, aceptar o rechazar el presupuesto, cancelar si cambio de idea, pagar (simulado) y valorar el trabajo.
- **HU-05:** Como cliente, quiero usar la app en mi idioma (por defecto, español).
- **HU-06:** Como recepción, quiero ver las solicitudes nuevas, aceptarlas o rechazarlas y preparar el presupuesto.
- **HU-07:** Como recepción, quiero asignar un responsable y ver un calendario sin solapes para no dar fechas de entrega sin control.
- **HU-08:** Como trabajador, quiero ver solo mis pedidos asignados y avanzar su estado para que el cliente sepa cómo va su coche.
- **HU-09:** Como administrador, quiero gestionar cuentas, roles, equipo, almacén, informes y ajustes del taller.

## 4. Requisitos Funcionales (Notación EARS)

### 4.1 App móvil – Acceso
- **RF-01 (Registro):** CUANDO un usuario nuevo complete nombre, apellidos, email, contraseña y repetir contraseña y pulse "Crear cuenta", ENTONCES el sistema creará una cuenta con rol `cliente`, iniciará la sesión y abrirá Inicio. El teléfono no se pide al registrarse (se añade luego en Mi perfil, RF-19). SI el email ya existe (`EMAIL_EXISTS`), ENTONCES mostrará el error en el campo email sin crear la cuenta. SI las contraseñas no coinciden o no cumplen la regla de la API (mínimo 8 caracteres, una mayúscula y un número), ENTONCES el botón no enviará el formulario y mostrará el error en el campo.
- **RF-02 (Inicio de sesión):** CUANDO el usuario introduzca email y contraseña válidos, ENTONCES el sistema guardará la sesión (access + refresh token) y abrirá Inicio. SI son incorrectos (`INVALID_CREDENTIALS`), ENTONCES mostrará "Email o contraseña incorrectos" sin indicar cuál falla. SI la cuenta está desactivada (`ACCOUNT_DISABLED`), ENTONCES lo indicará.
- **RF-03 (Recuperar contraseña):** CUANDO el usuario pulse "He olvidado mi contraseña" e introduzca su email, ENTONCES el sistema mostrará siempre el mismo mensaje de confirmación (exista o no el email). CUANDO el usuario abra el enlace del correo (`evolve://reset-password?token=…`), ENTONCES la app abrirá la pantalla "Nueva contraseña" para escribirla dos veces. SI el enlace ha caducado o ya se usó (`TOKEN_EXPIRED`), ENTONCES lo indicará y ofrecerá pedir otro.
- **RF-04 (Sesión):** MIENTRAS la sesión esté abierta, EL SISTEMA DEBE renovar el access token con el refresh token sin pedir login. SI el refresh token no es válido, ENTONCES volverá a la pantalla de login.

### 4.2 App móvil – Inicio y nuevo pedido (4 pasos)
- **RF-05 (Inicio):** CUANDO el cliente inicie sesión, ENTONCES el sistema mostrará un saludo con su nombre, el número de reservas, una tarjeta clicable con su último pedido (abre el detalle) y el botón "Iniciar nuevo pedido". La barra inferior fija tendrá 4 secciones: Inicio, Mis reservas, Mi perfil y Evolve. La cabecera mostrará la campana de notificaciones con indicador de no leídas.
- **RF-06 (Paso 1 – Vehículo):** CUANDO el cliente pulse "Iniciar nuevo pedido", ENTONCES el sistema le dejará elegir uno de sus vehículos o añadir uno nuevo con marca y modelo (obligatorios), año (numérico, entre 1950 y el año actual) y matrícula. La validación se hará al pulsar "Continuar", no al escribir; los campos con error se marcarán con borde, icono y mensaje (nunca solo con color) y el foco irá al primer campo con error. SI la matrícula ya existe (`PLATE_EXISTS`), ENTONCES lo indicará en ese campo. Al continuar se crea el pedido en estado `borrador`.
- **RF-07 (Paso 2 – Fotos):** CUANDO el cliente esté en el paso 2, ENTONCES el sistema le permitirá subir hasta 5 fotos del coche (solo imágenes, máximo 10 MB cada una, sin comprimirlas en el móvil), recomendando los 4 ángulos principales (frontal, trasera, lateral izquierdo y lateral derecho). Sin fotos se ve solo la zona de subida; con fotos, una cuadrícula de 3 columnas con botón X para quitar cada una. SI una foto supera los 10 MB o no es una imagen (`INVALID_FILE`), ENTONCES no se subirá y se indicará el motivo en esa foto.
- **RF-08 (Paso 3 – Modificaciones):** CUANDO el cliente esté en el paso 3, ENTONCES el sistema mostrará los tipos de modificación del catálogo como tarjetas de selección múltiple (color, vinilo, llantas, suspensión, kit exterior, iluminación), un detalle por tipo, una descripción libre y la opción de añadir referencias de pieza (foto propia o pieza del almacén). EL SISTEMA DEBE exigir al menos una modificación para continuar. El banner "Previsualizar con IA" abre el Estudio IA (RF-21).
- **RF-09 (Paso 4 – Fecha y franja):** CUANDO el cliente esté en el paso 4, ENTONCES el sistema mostrará los días y franjas libres del taller (dentro del horario de apertura) y un resumen calculado a partir de lo elegido en los pasos anteriores. "Solicitar presupuesto" abre el diálogo de confirmación.
- **RF-10 (Confirmar y enviar):** CUANDO el cliente pulse "Enviar" en el diálogo de confirmación, ENTONCES el sistema deshabilitará el botón mientras envía, pasará el pedido a `solicitado`, reservará la cita de entrada y mostrará la pantalla de éxito (sin botón volver ni barra inferior) con un botón que lleva a Mis reservas. SI la franja se ha ocupado mientras tanto (`SLOT_TAKEN`), ENTONCES mostrará el aviso y volverá a la elección de franja. SI falla la red, ENTONCES mantendrá el diálogo abierto con un mensaje y volverá a habilitar el botón.

### 4.3 App móvil – Reservas y seguimiento
- **RF-11 (Mis reservas):** CUANDO el cliente abra "Mis reservas", ENTONCES el sistema listará solo sus pedidos, del más reciente al más antiguo, cada uno con su etiqueta de estado (texto + color). Los chips de arriba filtrarán por estado. La lista hace scroll y la barra inferior queda fija.
- **RF-12 (Estado del pedido):** El sistema mostrará siempre el estado que figura en la base de datos, traducido a la etiqueta del diseño según la tabla de la sección 5 del `plan.md`. Al abrir la app, volver a la pantalla o deslizar para refrescar, el estado se actualizará.
- **RF-13 (Detalle del pedido):** CUANDO el cliente abra un pedido, ENTONCES el sistema mostrará código, vehículo, modificaciones, diseño aprobado, progreso (%), entrega estimada, presupuesto (si lo hay) y el seguimiento con los cambios de estado visibles para el cliente.
- **RF-14 (Responder presupuesto):** CUANDO el pedido esté en `presupuestado`, ENTONCES el cliente verá las líneas, la base imponible, el IVA (21 %) y el total, y podrá aceptarlo (el pedido pasa a `aceptado`) o rechazarlo con un motivo opcional (vuelve a `solicitado` para un presupuesto nuevo).
- **RF-15 (Cancelar cita):** CUANDO el cliente pulse "Cancelar cita" en un pedido en `borrador`, `solicitado`, `presupuestado`, `aceptado` o `programado`, ENTONCES el sistema pedirá confirmación y, al confirmar, pasará el pedido a `cancelado` y liberará sus citas. SI el pedido ya está en el taller (`ORDER_NOT_CANCELLABLE`), ENTONCES el botón no se mostrará.
- **RF-40 (Reabrir pedido rechazado):** CUANDO el cliente pulse "Reabrir pedido" en un pedido `rechazado`, ENTONCES el sistema pedirá confirmación, pasará el pedido a `borrador` conservando vehículo, fotos, modificaciones y diseños, quitará la marca de aceptado por el taller (al reenviarlo vuelve a ser una solicitud nueva) y registrará en el historial el paso `rechazado → borrador`. El cliente podrá editarlo y enviarlo de nuevo (RF-10), y volverá a `solicitado`. El motivo del rechazo se conserva en el historial. SI el pedido ya no está `rechazado` (`INVALID_TRANSITION`), ENTONCES se mostrará el aviso y se refrescará el pedido.
- **RF-16 (Pago simulado):** CUANDO el pedido tenga un presupuesto aceptado, ENTONCES el cliente podrá pagar el total o una parte (método simulado, sin pasarela real) y verá lo pagado y lo pendiente. SI el importe supera lo pendiente (`INVALID_AMOUNT`) o ya está pagado (`ALREADY_PAID`), ENTONCES no se registrará el pago.
- **RF-17 (Valoración):** CUANDO el pedido esté `entregado` (no antes, tampoco en "Listo para recoger"), ENTONCES el cliente podrá valorarlo una sola vez con una puntuación de 1 a 5 y un comentario opcional.
- **RF-18 (Notificaciones):** CUANDO cambie el estado de un pedido, haya un presupuesto disponible o un diseño listo, ENTONCES el sistema creará una notificación para el cliente, visible en la campana, que se podrá marcar como leída (una o todas). El cliente podrá activar o desactivar cada tipo en Perfil › Notificaciones.

### 4.4 App móvil – Perfil y taller
- **RF-19 (Mi perfil):** CUANDO el cliente abra "Mi perfil", ENTONCES podrá ver y editar avatar, nombre, apellidos, email, teléfono y DNI, gestionar sus vehículos, cambiar la contraseña (pidiendo la actual; `WRONG_PASSWORD` si no coincide), elegir el idioma de la app (spec 002) y cerrar sesión (invalida el refresh token).
- **RF-20 (Sección Evolve):** CUANDO el cliente abra la sección "Evolve", ENTONCES el sistema mostrará nombre, dirección, contacto y horario del taller (de los ajustes `general`) y el botón "Cómo llegar", que abre la app de mapas.

### 4.5 App móvil – Estudio IA y vista 360º
- **RF-21 (Generar diseño):** CUANDO el cliente pida una previsualización con IA en un pedido en borrador que tenga fotos, ENTONCES el sistema enviará la petición (texto de las modificaciones y fotos) y mostrará el estado "Generando…" mientras consulta el progreso del trabajo. SI el pedido no tiene fotos (`NO_VEHICLE_PHOTOS`), ENTONCES mostrará el estado "Sin fotos" con acceso al paso 2. SI la IA falla, ENTONCES mostrará el estado de error con opción de reintentar.
- **RF-22 (Vista 360º):** CUANDO la versión esté lista, ENTONCES el sistema mostrará un visor que gira el coche modificado con 8 fotogramas en orden de giro (frontal, frontal_izq, lateral_izq, trasera_izq, trasera, trasera_der, lateral_der, frontal_der) al arrastrar el dedo.
- **RF-23 (Historial de versiones):** CUANDO el cliente pida un cambio sobre el diseño, ENTONCES el sistema creará una versión nueva ("Versión 2 · Actual") sin borrar las anteriores, y permitirá "Volver a versión N" y regenerar un fotograma concreto.
- **RF-24 (Límite diario):** EL SISTEMA DEBE mostrar cuántas generaciones le quedan hoy al cliente. SI ha llegado al límite configurado en Ajustes (`DAILY_LIMIT`, 3 por defecto), ENTONCES desactivará el botón de generar e indicará que podrá volver mañana.
- **RF-25 (Usar en el pedido):** CUANDO el cliente pulse "Usar en pedido", ENTONCES esa versión quedará como la aprobada para pedir presupuesto y volverá al flujo del pedido. SI la versión aún no está lista (`DESIGN_NOT_READY`), ENTONCES el botón no estará disponible.

### 4.6 Panel de escritorio
- **RF-26 (Acceso por rol):** CUANDO un usuario inicie sesión en el panel, ENTONCES el sistema mostrará en la barra lateral solo los módulos que su rol puede ver según `permisos_rol`, y ocultará o deshabilitará las acciones de edición que no tenga. Un `cliente` no podrá entrar al panel. SI las credenciales fallan, ENTONCES se mostrará el mensaje bajo el formulario.
- **RF-27 (Dashboard):** CUANDO se abra el panel, ENTONCES el sistema mostrará el resumen del día (solicitudes nuevas, pedidos en curso, entregas de hoy, stock bajo), la agenda y la carga de trabajo del equipo.
- **RF-28 (Pedidos):** CUANDO recepción abra "Pedidos", ENTONCES el sistema mostrará una tabla con pestañas por estado; las solicitudes enviadas desde el móvil aparecerán en "Solicitudes nuevas" con la etiqueta "Esperando presupuesto" y, una vez aceptadas por el taller (RF-29), en "Aceptadas, preparando presupuesto". "Nuevo pedido" abrirá el diálogo para crear un pedido desde el taller (cliente y vehículo existentes).
- **RF-29 (Aceptar o rechazar solicitud):** CUANDO recepción acepte una solicitud `solicitado`, ENTONCES el pedido seguirá en `solicitado`, el sistema guardará cuándo se aceptó (`aceptado_por_taller_en`) y el pedido dejará de contar como solicitud nueva. SI ya estaba aceptada (`ALREADY_ACCEPTED`), ENTONCES no se volverá a aceptar. CUANDO la rechace, ENTONCES deberá indicar un motivo, el pedido pasará a `rechazado`, se liberarán sus citas y el cliente verá el motivo y podrá reabrirlo (RF-40).
- **RF-30 (Presupuesto):** CUANDO recepción prepare el presupuesto, ENTONCES podrá añadir líneas de servicio, pieza u otro concepto (cantidad × precio unitario congelado) y el sistema calculará base, IVA y total. CUANDO lo envíe, ENTONCES el pedido pasará a `presupuestado` y el cliente recibirá una notificación. SI no tiene líneas (`QUOTE_EMPTY`), ENTONCES no se enviará.
- **RF-31 (Responsable):** CUANDO recepción asigne un responsable a un pedido, ENTONCES el sistema lo guardará y lo anotará en el historial. SI el empleado está ausente, de vacaciones o de baja (`EMPLOYEE_UNAVAILABLE`), ENTONCES no lo permitirá y dirá hasta cuándo no está disponible.
- **RF-32 (Cambiar estado):** CUANDO recepción o el responsable cambie el estado de un pedido, ENTONCES el sistema solo permitirá las transiciones de `ORDER_TRANSITIONS` (`aceptado → programado → en_proceso ⇄ esperando_piezas → listo → entregado`), guardará progreso, fecha y una nota (visible o no para el cliente) y notificará al cliente. SI la transición no es válida (`INVALID_TRANSITION`), ENTONCES mostrará el aviso.
- **RF-33 (Calendario):** CUANDO recepción abra el calendario, ENTONCES el sistema mostrará las citas (entrada, trabajo, revisión, entrega) por día y empleado y los pedidos con su entrega estimada, marcando los que la superan. CUANDO se cree o mueva una cita que se solape con otra del mismo empleado, ENTONCES el sistema la rechazará (`SLOT_TAKEN`).
- **RF-34 (Pedidos del trabajador):** CUANDO un usuario `empleado` abra "Pedidos", ENTONCES solo verá los pedidos de los que es responsable.
- **RF-35 (Equipo):** CUANDO el administrador o el jefe de taller gestione el equipo, ENTONCES podrá dar de alta empleados (puesto, especialidad, capacidad semanal), cambiar su disponibilidad y darlos de baja (fecha de baja, sin borrar el historial). SI el empleado tiene pedidos activos (`EMPLOYEE_HAS_ORDERS`), ENTONCES avisará antes de la baja.
- **RF-36 (Cuentas y roles):** CUANDO el administrador cree o edite una cuenta, ENTONCES podrá asignarle un rol, activarla o desactivarla y forzar un cambio de contraseña. EL SISTEMA DEBE impedir quitar el rol o desactivar al último administrador (`LAST_ADMIN`) y que un usuario se borre a sí mismo (`SELF_DELETE`).
- **RF-37 (Almacén):** CUANDO se gestione el almacén, ENTONCES el stock de una pieza solo cambiará mediante movimientos (entrada de compra, salida a pedido, devolución, ajuste). SI una pieza baja de su mínimo, ENTONCES se avisará al personal con una notificación de stock bajo. SI no hay stock suficiente para un pedido (`INSUFFICIENT_STOCK`), ENTONCES no se asignará. Las compras a proveedor se crean, se siguen y se reciben (total o parcialmente).
- **RF-38 (Informes y valoraciones):** CUANDO el administrador genere un informe (rendimiento, facturación, almacén o valoraciones) para un periodo, ENTONCES el sistema lo creará en CSV y lo dejará para descargar.
- **RF-39 (Configuración):** CUANDO el administrador abra Configuración, ENTONCES podrá editar los datos generales y de negocio del taller, los avisos automáticos, los permisos por rol y los ajustes de IA (generaciones diarias por cliente, gasto máximo mensual, modo demo).

## 5. Requisitos No Funcionales
- **RNF-01 (Usabilidad móvil):** Pedir presupuesto se completa en 4 pasos + confirmación desde Inicio; botones de al menos 48 px de alto; un botón deshabilitado se ve al 55 % de opacidad y no responde.
- **RNF-02 (Idioma):** Español como idioma principal y de respaldo; interfaz multiidioma según `specs/002-multiidioma`.
- **RNF-03 (Seguridad):** Hash de contraseñas, JWT de 15 min, refresh token hasheado, permisos por rol en cada endpoint, URLs firmadas para los archivos, clave de Gemini solo en el servidor.
- **RNF-04 (Consistencia):** Móvil y panel usan la misma API; un cambio hecho en el panel se ve en el móvil en la siguiente carga o refresco.
- **RNF-05 (Accesibilidad):** Los errores nunca dependen solo del color (borde + icono + texto); diálogos con foco atrapado y cierre con Esc/clic fuera en escritorio; etiquetas de estado siempre con texto.
- **RNF-06 (Diseño):** Se respetan los tokens de Figma: móvil con tema oscuro por defecto, Barlow Condensed en titulares e Inter en cuerpo, radios 0 salvo botones de icono y avatar; escritorio con tema claro, sidebar fija de 248 px y ancho mínimo de 1280 px.
- **RNF-07 (Plataformas):** Solo Android y escritorio. No hay versión iPhone ni web para el cliente.
- **RNF-08 (Coste):** Todo gratuito; la IA respeta el límite diario por cliente y el gasto máximo mensual configurado.
- **RNF-09 (IA asíncrona):** Generar un diseño nunca bloquea la app: la API responde 202 con un `job_id` y la app consulta el progreso.

## 6. Casos Límite
- **LC-01:** Descripción vacía → permitida; al menos una modificación es obligatoria para enviar.
- **LC-02:** Se pierde la conexión al pulsar "Enviar" → no se crea la solicitud, el diálogo sigue abierto con un mensaje y el botón se vuelve a habilitar.
- **LC-03:** Dos clientes eligen la misma franja a la vez → la API bloquea la fila del empleado y el trigger hace de respaldo; solo el primero la consigue y el segundo recibe `SLOT_TAKEN`.
- **LC-04:** El cliente cancela justo cuando recepción envía el presupuesto → prevalece la primera operación; la segunda recibe `INVALID_STATE` o `INVALID_TRANSITION` y la app refresca el pedido.
- **LC-05:** Se intenta asignar un pedido a un empleado de baja o de vacaciones → `EMPLOYEE_UNAVAILABLE`.
- **LC-06:** El cliente pulsa varias veces "Generar" → el botón se bloquea tras el primer toque y cada generación cuenta para el límite diario.
- **LC-07:** El cliente responde a un presupuesto que ya respondió en otro dispositivo → `QUOTE_ALREADY_ANSWERED` y se refresca.
- **LC-08:** El access token caduca en mitad de una acción → se renueva con el refresh token y se repite la petición una vez; si falla, vuelve al login.
- **LC-09:** Se recibe una compra dos veces → `ALREADY_RECEIVED`, el stock no se duplica.
- **LC-10:** El cliente reabre un pedido rechazado desde dos dispositivos a la vez → solo se aplica la primera; la segunda recibe `INVALID_TRANSITION`.
- **LC-11:** Un pedido reabierto tenía una cita de entrada → la cita se canceló al rechazarlo; al reenviar el pedido se elige una franja nueva (RF-09).

## 7. Fuera de Alcance (Fuera de este MVP)
- **Réplica 3D (extra):** minirréplica del coche modificado (GLB/STL o impresa en el taller). La API ya tiene los endpoints con un proveedor de demostración; las pantallas se especificarán en un spec posterior (`003-replica-3d`).
- Notificaciones push por Firebase (las notificaciones se guardan en la BD y se consultan por la API).
- Informes en PDF (solo CSV).
- Pagos reales, tienda online de piezas, versión iPhone o web.
- Garantizar que el resultado de la IA sea idéntico al resultado real.

## 8. Criterios de Finalización
- Flujo completo: el cliente se registra → crea el pedido en 4 pasos (con o sin diseño IA) → recepción acepta la solicitud → envía el presupuesto → el cliente lo acepta → recepción asigna responsable y programa → el trabajador pasa a En proceso y a Listo → se entrega → el cliente paga (simulado) y valora. El cliente ve cada estado en su móvil.
- Los roles restringen correctamente qué ve y qué puede editar cada usuario.
- La app se puede usar entera en español, inglés y catalán (spec 002).
- Pasan `pytest` de la API, los tests de móvil y escritorio y la colección de Postman (133/133).

## 9. Decisiones cerradas (03/12/2026)
- **Tamaño de fotos:** límite de 10 MB por foto (`MAX_UPLOAD_MB=10` en la API). El móvil no comprime antes de subir.
- **Valoraciones:** solo se valora un pedido `entregado`. Se corrige el texto de Figma, que decía "Listo para recoger".
- **Pedidos rechazados:** se pueden reabrir: `rechazado → borrador → solicitado`, con registro en el historial (RF-40).
- **Panel de escritorio:** C# (ver `plan.md`, sección 1).
- **Idiomas:** español (principal), inglés y catalán (spec 002).

## 10. Decisiones cerradas (10/12/2026)
- **Solicitud aceptada por el taller:** se guarda en la columna `pedidos.aceptado_por_taller_en` (fecha). El estado sigue siendo `solicitado`, así que la máquina de estados y las etiquetas no cambian.
- **Panel de escritorio:** Windows Forms.

## 11. Decisiones cerradas (14/12/2026, T6)
- **Registro sin teléfono:** se sigue el Figma; el teléfono se añade en Mi perfil.
- **Regla de contraseña:** la app avisa con la misma regla que la API (8 caracteres, una mayúscula y un número). La API sigue siendo la que decide.
- **Recuperar contraseña:** dos pantallas propias con el estilo del login (no hay pantalla en Figma): pedir el email y, desde el enlace del correo, fijar la contraseña nueva.

### Decisiones cerradas (14/12/2026, T8)
- **Matrícula obligatoria** en el paso 1 (la API la exige, de 4 a 15 caracteres). Marca y modelo también son obligatorios y el año es opcional. Hay que corregir el texto de ayuda del Figma ("el año y la matrícula son opcionales").
- **Elegir un vehículo guardado:** si el cliente ya tiene vehículos, el paso 1 los muestra como tarjetas seleccionables encima, con una tarjeta "Añadir otro vehículo" que abre el formulario del Figma. Si no tiene ninguno, se ve directamente el formulario.
- **Ángulo de cada foto:** después de elegir la foto, el cliente indica su ángulo en un diálogo. Primero salen los 4 recomendados (frontal, trasera, lateral izquierdo y lateral derecho) y solo los ángulos que aún no tienen foto. Las fotos son del vehículo: si el coche ya tenía fotos, el paso 2 las muestra y cuentan para el máximo de 5.
- **Borrador al cambiar de vehículo:** la API no permite cancelar un `borrador`. Si el cliente vuelve al paso 1 y elige otro coche, se crea un borrador nuevo y el anterior se queda como `borrador`.

### Decisiones cerradas (14/12/2026, T9)
- **Paso 3, detalle y referencias:** cada tarjeta elegida muestra un campo opcional "Detalle" (por ejemplo, "Rojo cereza") y un botón para adjuntar una foto de referencia propia (una por tipo, hasta 10 MB). Si el cliente desmarca un tipo, su detalle y su foto de referencia se quitan.
- **Paso 3, pieza del almacén:** [NECESITA ACLARACIÓN] la API no tiene un endpoint para que el cliente vea las piezas del almacén (`/parts` es solo de administración), así que de momento el móvil no ofrece "pieza del almacén". Hace falta decidir si se añade un endpoint de cliente (parte de la API) o se quita del RF-08.
- **Paso 3, nombres del catálogo:** se muestran tal cual los devuelve `GET /modification-types`. Hasta que la API traduzca el catálogo (RF-I09, tarea TI4) salen en español en los tres idiomas.
- **Paso 4, fecha y franja:** el campo "Fecha preferida" del Figma abre el calendario de Material con los días sin franjas libres deshabilitados; debajo, una cuadrícula con las horas (franjas de 30 minutos) y las ocupadas deshabilitadas.
- **Paso 4, días que se ofrecen:** desde mañana y durante 30 días. Hoy no se ofrece porque la API no marca como pasadas las franjas que ya han empezado y las rechaza al enviar.
- **"Previsualizar con IA":** hasta la T10 avisa "Disponible próximamente".
