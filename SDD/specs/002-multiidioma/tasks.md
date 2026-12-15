# Tareas: Multiidioma ("EVOLVE")

Responsables: **P1 (Saul)** = app móvil · **P2 (Iker)** = panel de escritorio · **P3 (Dan)** = API, BD e IA

## API y base de datos (P3)
- [ ] **TI1: Esquema — idioma del usuario y traducciones del catálogo**
  - **RF cubierto:** RF-I03, RF-I09
  - **Descripción:** Añadir `usuarios.idioma` y `traducciones_catalogo` a `sql/evolve_bbdd.sql` con datos de prueba en `en` y `ca`; actualizar `tests/sqlite_schema.py`. Avisar al equipo del cambio de esquema.
  - **Hecho cuando:** El script carga en MariaDB/MySQL y `pytest` sigue en verde.

- [ ] **TI2: Módulo `app/i18n` y errores traducidos**
  - **RF cubierto:** RF-I05, RF-I06, RF-I07
  - **Descripción:** `current_language()`, `t()` con respaldo a español, ficheros `es/en/ca.json` y traducción del `message` en `ApiError.to_response()`.
  - **Hecho cuando:** Los tests de `Accept-Language` (`en`, `fr`, sin cabecera) pasan y el `code` no cambia.

- [ ] **TI3: Idioma en perfil, registro y `/auth/me`**
  - **RF cubierto:** RF-I01, RF-I02, RF-I03, RF-I04
  - **Hecho cuando:** `PATCH /me/profile` guarda `es`, `en` o `ca`, rechaza otros valores y `/auth/me` devuelve el idioma.

- [ ] **TI4: Catálogo, notificaciones y correos en el idioma del usuario**
  - **RF cubierto:** RF-I09, RF-I10
  - **Hecho cuando:** El catálogo sale traducido o en español si falta la traducción, y una notificación de cambio de estado se crea en el idioma del cliente.

- [ ] **TI5: Postman con `Accept-Language`**
  - **RF cubierto:** RF-I06
  - **Hecho cuando:** La colección pasa entera con `lang=es` y con `lang=en`.

## App móvil (P1)
- [ ] **TI6: Recursos `strings.xml` en es, en y ca**
  - **RF cubierto:** RNF-I01, RNF-I02, RF-I05
  - **Descripción:** Sacar todos los textos a `values/strings.xml` (español) y crear `values-en` y `values-ca` con el glosario del plan. `lint` con `MissingTranslation` como error.
  - **Hecho cuando:** No queda ningún texto fijo en layouts ni en código y el test de claves pasa.

- [ ] **TI7: Selector de idioma y cabecera `Accept-Language`**
  - **RF cubierto:** RF-I01, RF-I02, RF-I03, RF-I06, LC-I01
  - **Hecho cuando:** La app arranca en el idioma del móvil (o en español), cambia al momento desde Mi perfil, lo recuerda al reabrir y lo envía a la API.

- [ ] **TI8: Estados, errores y formatos regionales**
  - **RF cubierto:** RF-I07, RF-I08, RF-I11, RF-I12
  - **Hecho cuando:** `EstadoPedidoUi` y `ErrorMapper` pasan sus tests en los tres idiomas, y fechas e importes salen con el formato de cada idioma.

## Panel de escritorio (P2)
- [ ] **TI9: Recursos de idioma y selector en el panel**
  - **RF cubierto:** RF-I04, RF-I05, RF-I08, RF-I11, RNF-I01
  - **Descripción:** `Strings.resx` (español, neutro), `Strings.en.resx` y `Strings.ca.resx` con las mismas claves que el móvil; `AplicarTextos()` en cada vista; selector en Configuración y en la Topbar.
  - **Hecho cuando:** Todas las vistas cambian de idioma sin reiniciar y el test de claves pasa.

## Traducciones (Todos)
- [ ] **TI11: Revisión de traducciones con IA**
  - **RF cubierto:** RNF-I02
  - **Descripción:** Quien añade textos los escribe en español; la IA propone `en` y `ca` usando el glosario del plan; otro miembro lo revisa en la Pull Request.
  - **Hecho cuando:** Cada Pull Request con textos nuevos incluye los tres idiomas y la aprobación de otro miembro.

## Cierre
- [ ] **TI10 (Todos): Revisión en los tres idiomas**
  - **RF cubierto:** Criterios de finalización del spec 002, RNF-I03
  - **Hecho cuando:** El flujo completo del spec 001 se recorre en `es`, `en` y `ca` sin textos cortados, solapados ni sin traducir.
