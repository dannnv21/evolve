# EVOLVE API — guía para Claude Code

Proyecto académico de 2º DAM (equipo de Dan Vergara, DVA). EVOLVE es un taller de modificaciones estéticas de coches (llantas, alerones, body kits, vinilos, LED…). Tiene tres piezas:

- una **app Android para clientes**;
- un **panel de escritorio para el taller**;
- esta **API REST en Flask**, que da servicio a las dos.

El contexto completo del proyecto (flujo de negocio, decisiones tomadas y su motivo, pendientes) está en `docs/CONTEXTO_PROYECTO.md`. Léelo antes de proponer cambios de diseño.

## Restricción principal

Todo debe ser **gratuito, open source o de coste 0**. No propongas servicios de pago ni dependencias con licencia comercial.

## Comandos

```bash
pip install -r requirements.txt
cp .env.example .env
mysql -u root -p < sql/evolve_bbdd.sql     # recrea la BD con datos de prueba (borra la anterior)
flask --app run seed-storage               # archivos de muestra para los datos de prueba
flask --app run run --port 8000 --debug    # API en http://localhost:8000/api/v1
flask --app run ai-worker [--once]         # worker de trabajos de IA
pytest                                     # 35 tests, usan SQLite en memoria (no necesitan MySQL)
```

Todos los usuarios de prueba tienen la contraseña `Evolve2026!`:

| Rol | Email |
|---|---|
| admin | daniel@evolve.test |
| jefe_taller | javier@evolve.test |
| empleado | andrea@evolve.test |
| cliente | alex@correo.test |

## Arquitectura

- `app/__init__.py`: `create_app()` (application factory). Registra los blueprints bajo `/api/v1`.
- `app/routes/client/` tiene los endpoints de la app Android y `app/routes/admin/` los del panel. Las rutas solo validan y delegan.
- `app/schemas/`: modelos Pydantic v2 de entrada. Un `ValidationError` se convierte en un 400 con errores por campo.
- `app/services/`: lógica de negocio (pedidos, franjas, stock, diseños, notificaciones, ajustes).
- `app/db.py`: capa fina sobre SQL **parametrizado** con placeholders `%s` (sin ORM).
  - En producción usa PyMySQL contra MySQL.
  - En los tests usa sqlite3; la capa traduce `%s` a `?` y quita `FOR UPDATE` / `SKIP LOCKED`.
- `app/security.py`: JWT HS256 de 15 min, refresh token opaco guardado como hash sha256 en `tokens_usuario`, y los decoradores `login_required`, `roles_required` y `staff_permission(module, write)`. Este último lee los permisos de la tabla `permisos_rol`.
- `app/storage.py`: archivos en `STORAGE_DIR/bucket/key`, una fila por archivo en la tabla `archivos`, y URLs firmadas (itsdangerous) servidas por `/api/v1/files/<token>`.
- `app/ai/`: el flujo de IA tiene estas piezas:
  - **Proveedores de imagen:** `demo` (sin red), `cloudflare` (FLUX.2 [klein] 4B en Workers AI, multipart; el que se usa) y `gemini` (REST `generateContent`, de pago). Tope global `AI_DAILY_IMAGE_LIMIT`.
  - **Proveedor 3D:** solo el de demo.
  - **Worker:** consume la cola de la tabla `trabajos_ia` reservando cada trabajo con un `UPDATE … WHERE estado = 'en_cola'` (no usa `SKIP LOCKED` porque MariaDB 10.4 de XAMPP no lo admite).
- `tests/sqlite_schema.py` convierte `sql/evolve_bbdd.sql` a SQLite y añade los triggers equivalentes. Si cambias el SQL, comprueba que los tests siguen pasando.

## Convenciones

- Nombres de variables claros, en inglés en el código y en español en la API.
  - En español: campos JSON, mensajes de error y valores de enum de la base de datos.
  - En inglés: funciones y variables de Python.
- Comentarios mínimos, solo cuando expliquen el porqué.
- Los errores siempre tienen este formato:

  ```json
  {"error": {"code": "CODIGO", "message": "…", "fields": {…}}}
  ```

  Lánzalos con las clases de `app/errors.py` (`BadRequest`, `NotFound`, `Conflict`…).
- Reglas de negocio que no se pueden romper:
  - **Franjas:** un empleado no puede tener dos citas que se solapen. El servicio comprueba el solape y bloquea la fila del empleado, y el trigger `trg_citas_no_solape` hace de respaldo. Si choca, la API responde 409 `SLOT_TAKEN`.
  - **Stock:** el stock solo cambia insertando en `movimientos_stock`, y un trigger actualiza `piezas.stock`. Si no hay suficiente, la API responde 409 `INSUFFICIENT_STOCK`.
  - **Estados:** los cambios de estado de pedidos y réplicas siguen `ORDER_TRANSITIONS` y `REPLICA_TRANSITIONS` de `app/constants.py`.
  - **Empleados:** un `empleado` solo ve los pedidos que tiene asignados.
- Cada endpoint nuevo lleva su test en `tests/` y su petición en la colección `postman/EVOLVE_API.postman_collection.json`.
- No subas `.env` ni claves. La clave de Gemini solo vive en el backend.

## Estado actual

- Funciona: 133 endpoints, 35 tests en verde, y la colección de Postman pasa entera (133/133) contra la API con la base de datos recién cargada.
- Probado contra MariaDB 10.4.32 (XAMPP): el script SQL carga, y login, pedidos, la regla de franjas (409), el calendario y el worker de IA funcionan.
- No probado: el proveedor Cloudflare contra la API real (tiene tests con respuestas simuladas) ni el de Gemini (además, la generación de imágenes de Gemini ya no está en el nivel gratuito).
- Pendiente: modelo 3D real (TRELLIS o Hunyuan3D), notificaciones push por FCM e informes en PDF. Más detalle en `docs/CONTEXTO_PROYECTO.md`.
