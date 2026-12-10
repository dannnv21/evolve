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
- **Reparto:** P3 = **Dan** (API, BD e IA) · P2 = **Iker** (panel de escritorio WinForms) · P1 = **Saul** (app móvil Android).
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
2. **T4d (API y BD común), hecha en local el 10/12/2026:** columna `pedidos.aceptado_por_taller_en`, `ALREADY_ACCEPTED`, filtro `aceptada` en `GET /admin/orders`, resumen y reabrir. Test nuevo en `test_orders_flow.py`.
3. **TI1 (BD común, avisar a los tres), hecha en local el 10/12/2026:**
   - `usuarios.idioma` (por defecto `es`) y tabla `traducciones_catalogo`, con los textos en `en` y `ca` propuestos por Claude y pendientes de revisión.
   - `tests/sqlite_schema.py` no necesita cambios (convierte el SQL solo). Tests en `tests/test_multiidioma.py`; `pytest` pasa con 40 tests.
   - **Falta:** cargar el script en MariaDB (XAMPP) para comprobar que funciona, todavía no hay base de datos creada en este ordenador.
4. **TI2–TI5 (API):** módulo `app/i18n`, errores según `Accept-Language`, idioma en registro, perfil y `/auth/me`, catálogo, notificaciones y correos traducidos, Postman con `Accept-Language`.
5. Después: móvil (T5–T13, TI6–TI8) y panel WinForms (T14–T21, TI9).

## Decididas el 10/12/2026 (antes preguntas abiertas)
- **Solicitud aceptada por el taller (RF-28, RF-29):** se guarda en la columna `pedidos.aceptado_por_taller_en` (tarea T4d). El estado sigue siendo `solicitado`.
- **Textos en inglés y catalán:** los propone Claude con el glosario de `specs/002-multiidioma/plan.md` y el equipo los revisa.
