# Comandos y Directrices de Desarrollo (EVOLVE)
- **Idioma principal:** Español. La documentación, los commits y los textos base se escriben en español; la interfaz es multiidioma (es, en, ca) con el español como respaldo.
- **Norma de oro:** Ir paso a paso, una tarea de `tasks.md` cada vez, siguiendo los flujos de pantalla del Figma *Evolve · v1 · Ready for dev (Móvil + Escritorio)*.
- **Antes de modificar código existente:** explicar qué cambio se va a hacer y esperar confirmación del equipo.
- **Reparto:** Persona 1 = app móvil Android; Persona 2 = panel de escritorio; Persona 3 = API Flask, módulo de IA y conexión entre apps. La base de datos es común: cualquier cambio en `sql/evolve_bbdd.sql` se avisa a las tres personas y se actualiza `tests/sqlite_schema.py`.
- **Convenciones de la API:** código en inglés; campos JSON, enums y mensajes en español; errores con el formato `{"error": {"code", "message", "fields"}}`; cada endpoint nuevo con su test en `tests/` y su petición en Postman.
- **Comandos:** ver `COMO_EJECUTAR.md`.
