# Guía para Agentes de IA en EVOLVE
- Respetar siempre los principios de `docs/constitution.md`.
- Seguir estrictamente la metodología SDD: primero `spec.md`, después `plan.md`, después `tasks.md`, y solo entonces código.
- No dar libertad total: no crear archivos ni cambiar código existente sin decir antes qué se va a cambiar y pedir permiso.
- Marcar `[x]` una tarea solo cuando se cumpla su "Hecho cuando" y sus pruebas pasen.
- Las reglas de negocio están en la API (`evolve-api/app/services/`): las apps no las repiten ni acceden a la base de datos.
- Todo debe ser gratuito, open source o de coste 0.
- Multiidioma: ningún texto visible fijo en el código; cada texto nuevo se añade primero en español y luego en inglés y catalán (`specs/002-multiidioma`). Los códigos (estados, errores) no se traducen.
- Priorizar la sencillez: pocos pasos para el cliente en el móvil; interfaz clara por rol en escritorio, siguiendo el Figma.
- Si falta información, marcar `[NECESITA ACLARACIÓN]` en el spec en vez de inventar.
