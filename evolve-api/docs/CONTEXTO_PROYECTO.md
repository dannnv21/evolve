# EVOLVE · Contexto del proyecto

Resumen de las decisiones tomadas hasta ahora, para que quien siga el proyecto (personas o Claude Code) no tenga que repetir la investigación.

## 1. Qué es

**EVOLVE · Rebuild your Ride** es un taller de modificaciones estéticas de coches: llantas, alerones, body kits, vinilos, iluminación LED, pinzas de freno… Es el proyecto académico de 2º DAM de un equipo de estudiantes. El diseño de las pantallas está en Figma.

| Pieza | Para quién | Qué hace |
|---|---|---|
| App Android | Clientes | Registro, vehículos, pedidos, vista 360 con IA, presupuestos, pagos, réplicas, notificaciones |
| Panel de escritorio | Taller (admin, jefe de taller, empleados) | Pedidos, presupuestos, calendario, empleados, almacén, compras, informes, ajustes y permisos |
| API Flask (este repo) | Las dos anteriores | Toda la lógica y el acceso a datos |
| MySQL 8 | — | Esquema v3 en `sql/evolve_bbdd.sql` |

**Restricción del proyecto:** todo debe ser gratuito, open source o de coste 0.

## 2. Flujo principal (decidido)

1. El cliente crea un **pedido** en cuatro pasos:
   1. Elige el vehículo.
   2. Sube **fotos de su coche**, idealmente de los 4 ángulos (frontal, trasera, lateral izquierdo y lateral derecho), para que el resultado sea mejor.
   3. Describe las **modificaciones** y añade fotos de las piezas concretas que quiere (por ejemplo, este alerón y estas llantas).
   4. Elige la fecha y la franja de entrada al taller.
2. La API manda el texto y las fotos a **Gemini**, en dos pasos:
   - un modelo de texto (`gemini-2.5-flash`) interpreta la petición y prepara un plan con un prompt para cada vista;
   - un modelo de imagen (`gemini-2.5-flash-image`) genera las vistas del coche ya modificado.
3. Con las imágenes generadas se monta un **360 de 8 fotogramas**: frontal, frontal_izq, lateral_izq, trasera_izq, trasera, trasera_der, lateral_der y frontal_der. **No es un render 3D**: es un "spin" de imágenes, que basta para que el cliente vea cómo le quedaría.
4. El cliente puede pedir cambios. Cada petición crea una nueva **versión de diseño**, y puede volver a cualquier versión anterior. Hay un límite diario de generaciones, configurable en Ajustes.
5. El taller acepta el pedido y hace el **presupuesto** (servicios, piezas y otros conceptos, con un 21 % de IVA). El cliente lo acepta o lo rechaza; si lo rechaza, el pedido vuelve a `solicitado` para hacer un presupuesto nuevo.
6. El pedido avanza por sus estados, el cliente paga (puede hacerlo en varios pagos) y, cuando se entrega, puede valorar el trabajo.

**Opcional: la réplica 3D.** A partir de una versión del diseño se genera un modelo 3D para una minirréplica o juguete del coche modificado. Se entrega como archivo digital (GLB/STL) o impresa en el taller, a escala 1:43, 1:24 o 1:18 y en PLA, PETG o resina. Es lo único que necesita un modelo 3D de verdad.

## 3. Decisiones técnicas y su motivo

- **Base de datos: MySQL 8 (o MariaDB).** Es gratuita, es la que conoce el equipo y la que se da en clase. Los JSON (especificaciones, prompts) van en columnas JSON. Las reglas críticas tienen además triggers, para que se cumplan aunque alguien escriba en la base de datos sin pasar por la API.
- **Tabla `archivos`.** Todas las fotos y modelos se registran en una sola tabla (bucket, key, tipo MIME, tamaño, quién lo subió), y las demás tablas guardan solo `archivo_id`. Así se puede cambiar el almacenamiento (local, S3 o Supabase) sin tocar el esquema.
- **Columnas `UNSIGNED`.** Se usan en ids y cantidades que nunca pueden ser negativas.
- **Regla de franjas horarias.** Un empleado no puede tener dos citas que se solapen. La entrada al taller la gestiona recepción (los roles admin y jefe_taller): si todos tienen ya cita en esa franja, la API responde 409 `SLOT_TAKEN`.
- **Stock.** El stock solo cambia a través de movimientos (`movimientos_stock`) y un trigger actualiza `piezas.stock`, así queda el historial completo. Por debajo del mínimo, la API avisa al personal con una notificación `stock_bajo`.
- **IA asíncrona.** Generar imágenes tarda. La API responde 202 con un `job_id`, el trabajo queda en la tabla `trabajos_ia` y lo procesa un worker aparte. La app consulta el progreso en `GET /ai/jobs/{id}`.
- **Gemini.** Se usa la API de Google AI Studio, que tiene un nivel gratuito; la suscripción de pago de Gemini no da acceso a la API. La clave va solo en el `.env` del backend. Si se activan créditos de pago, conviene poner un límite de gasto y no activar la recarga automática.
- **3D para la réplica.** Para la réplica se probó **Hunyuan3D** (Hugging Face) y dio buen resultado. **TRELLIS** es la otra alternativa open source. Por ahora la API usa un proveedor de demostración (`app/ai/models3d.py`) que genera un GLB y un STL genéricos.
- **Herramientas descartadas:**
  - Qwen-Image-Edit-Multi-Image: estaba pausado.
  - Algunos Spaces de Hugging Face: dan error de duración de GPU en el nivel gratuito.
  - Midjourney y DALL·E 3: son de pago y no editan a partir de las fotos del cliente.
  - Al probarlo, se vio que la IA ponía el alerón mal si solo recibía una foto. Pasarle fotos de varios ángulos lo mejora.

## 4. Lo que ya está hecho

- **Esquema de base de datos v3:** `sql/evolve_bbdd.sql`, con datos de prueba y contraseñas reales. Tiene un ERD en Lucidchart.
- **Lista de endpoints:** 133 endpoints en 18 carpetas, documentados en un Doc aparte y en la colección de Postman.
- **Colección de Postman:** carpeta `postman/`, con un entorno Local y otro Mock, tests en cada petición y ejemplos de respuesta.
- **API Flask completa:** ver `README.md` y `CLAUDE.md`.
- **Tests:** 35 con pytest, y la colección de Postman pasa 133/133 contra la API.

## 5. Pendiente / siguientes pasos

1. ~~Arrancar la API contra MySQL real~~. Hecho el 25/11/2026 con MariaDB 10.4.32 (XAMPP). Se cambió el worker para no usar `SKIP LOCKED`.
2. Probar `AI_PROVIDER=gemini` con una clave real y ajustar los prompts para que la pieza quede en el sitio correcto y la vista sea coherente entre ángulos.
3. Conectar un **modelo 3D real** (Hunyuan3D o TRELLIS, por API de Hugging Face o en local) en `app/ai/models3d.py`.
4. **Notificaciones push** con Firebase Cloud Messaging (es gratis). La tabla de dispositivos y el endpoint ya existen.
5. **Informes en PDF.** Ahora solo se generan en CSV; para PDF se puede usar, por ejemplo, ReportLab, que es open source.
6. Conectar la app Android y el panel de escritorio a la API.
7. Despliegue gratuito, si hace falta para la demo. Hay que confirmar los niveles gratuitos actuales antes de elegir.

## 6. Material del proyecto que no está en este repo

- Diseño en Figma de la app y del panel (pide el enlace al equipo).
- ERD en Lucidchart del esquema v3.
- Doc con la lista de endpoints. Coincide con la colección de Postman, que es la referencia actualizada.
- Guía de entrega del curso, del Sprint 2 (Postman de los endpoints).
