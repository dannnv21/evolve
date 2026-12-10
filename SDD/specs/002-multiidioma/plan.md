# Plan Técnico: Multiidioma ("EVOLVE")

## 1. Idea general
- Cada pieza traduce **lo que muestra ella**: el móvil y el panel traducen su interfaz con sus propios recursos; la API traduce solo lo que genera ella (mensajes de error, notificaciones, correos y catálogo).
- Entre piezas solo viajan **códigos** (estados, `code` de error, tipos), que nunca se traducen (RF-I07). Así el mismo pedido se ve bien en cualquier idioma.
- El idioma activo viaja en la cabecera `Accept-Language` (`es`, `en`, `ca`) y se guarda en la cuenta (`usuarios.idioma`).
- Español = idioma por defecto y de respaldo en las tres piezas (Constitución 8).

## 2. App móvil (Android)
```
movil/app/src/main/res/
├── values/strings.xml          # español (por defecto y respaldo)
├── values-en/strings.xml       # inglés
├── values-ca/strings.xml       # catalán
└── xml/locales_config.xml      # declara es, en, ca para Android 13+
```
- Cambio de idioma con `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))` (AndroidX AppCompat 1.6+): funciona en todas las versiones, recrea las pantallas y Android recuerda la elección (RF-I01, RF-I02). En el `AndroidManifest` se activa `autoStoreLocales` para versiones anteriores a 13.
- `IdiomaActivity` (desde Mi perfil) lista los tres idiomas con su nombre en su propio idioma ("Español", "English", "Català").
- `AuthInterceptor` añade `Accept-Language` en cada petición con el idioma activo (RF-I06).
- Tras el login, si `GET /auth/me` devuelve un `idioma` distinto del activo, se aplica (RF-I03).
- **Claves:** nombres en minúsculas con prefijo por pantalla: `inicio_saludo`, `pedido_paso1_titulo`, `estado_solicitado`, `error_SLOT_TAKEN`… Los textos con datos usan parámetros (`<string name="inicio_saludo">Hola, %1$s</string>`) y los plurales usan `<plurals>` (`reservas_contador`).
- **Estados:** `EstadoPedidoUi` traduce el código con `getString(R.string.estado_<codigo>)` y le asigna el tono (tabla de la sección 5 del plan del spec 001).
- **Errores:** `ErrorMapper` busca `error_<code>`; si no existe, usa el `message` de la API (RF-I08).
- **Formatos:** `DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT)` y `NumberFormat.getCurrencyInstance(locale)` con moneda EUR (RF-I11).

## 3. Panel de escritorio (C#, Windows Forms)
```
escritorio/Evolve.Escritorio/Recursos/
├── Strings.resx        # español (recurso neutro: por defecto y respaldo)
├── Strings.en.resx     # inglés
└── Strings.ca.resx     # catalán
```
- En el `.csproj`: `<NeutralLanguage>es</NeutralLanguage>`, para que el español sea el respaldo cuando falta una clave (RF-I05).
- Al iniciar sesión y al elegir idioma: `CultureInfo.CurrentUICulture = CultureInfo.CurrentCulture = new CultureInfo("en")`.
- Cambio en caliente (RF-I04): cada formulario y `UserControl` tiene un método `AplicarTextos()` que lee `Strings.*`; el `ShellForm` lo llama en todas las vistas abiertas al cambiar de idioma. No se usa la localización del diseñador de Visual Studio (`Localizable=true`) para no tener tres copias de cada formulario.
- Mismas claves que el móvil cuando se refieren a lo mismo (`estado_solicitado`, `error_SLOT_TAKEN`) para que las etiquetas coincidan en las dos apps.
- Selector de idioma en Configuración › Idioma y en el menú del usuario de la Topbar; guarda con `PATCH /me/profile` (RF-I04).
- `EvolveClient` añade `Accept-Language` con el idioma activo (RF-I06).
- Formatos con la cultura activa: `fecha.ToString("d")`, `importe.ToString("C", cultura)` (RF-I11).

## 4. API (Flask) — cambios
### 4.1 Base de datos
```sql
ALTER TABLE usuarios
    ADD COLUMN idioma CHAR(2) NOT NULL DEFAULT 'es' AFTER telefono,
    ADD CONSTRAINT ck_usuarios_idioma CHECK (idioma IN ('es','en','ca'));

CREATE TABLE traducciones_catalogo (
    entidad     ENUM('tipo_modificacion','servicio','categoria_pieza') NOT NULL,
    entidad_id  SMALLINT UNSIGNED NOT NULL,
    idioma      CHAR(2)      NOT NULL,          -- en, ca (el español está en la tabla original)
    nombre      VARCHAR(80)  NOT NULL,
    descripcion VARCHAR(255) NULL,
    PRIMARY KEY (entidad, entidad_id, idioma)
) ENGINE=InnoDB;
```
- El texto en español sigue en las tablas originales (`tipos_modificacion.nombre`, `servicios.nombre`…), así no se rompe nada de lo que ya funciona.
- Los cambios se añaden a `sql/evolve_bbdd.sql` (con datos de prueba en `en` y `ca`) y a `tests/sqlite_schema.py`. Se avisa a las tres personas (cambio de esquema común).

### 4.2 Código
| Fichero | Cambio | RF |
|---|---|---|
| `app/i18n/__init__.py` (nuevo) | `SUPPORTED = ("es","en","ca")`, `DEFAULT = "es"`, `current_language()` (lee `Accept-Language` con `request.accept_languages.best_match`), `t(key, lang=None, **params)` con respaldo a `es` | RF-I05, RF-I06 |
| `app/i18n/es.json`, `en.json`, `ca.json` (nuevos) | Mensajes por clave: `errors.SLOT_TAKEN`, `notifications.estado_pedido.title`… | RF-I06, RF-I10 |
| `app/errors.py` | `ApiError.to_response()` traduce el mensaje con `t("errors." + code)` si existe la clave; si no, deja el texto actual en español | RF-I06 |
| `app/schemas/accounts.py` | `ProfileUpdateIn` acepta `idioma: Literal["es","en","ca"]` | RF-I02, RF-I04 |
| `app/routes/client/auth.py` | `/auth/register` guarda el idioma de `Accept-Language`; `/auth/me` devuelve `idioma` | RF-I01, RF-I03 |
| `app/routes/client/catalog.py`, `routes/admin/services.py` | `LEFT JOIN traducciones_catalogo` con `COALESCE(tr.nombre, s.nombre)` | RF-I09 |
| `app/services/notifications.py` | Redacta título y cuerpo con `t(..., lang=destinatario.idioma)` | RF-I10 |
| `app/services/mailer.py` y quien lo llama | Asunto y cuerpo del correo con plantillas por idioma | RF-I10 |
| `app/ai/providers.py` | Sin cambios: el plan ya pide los prompts en inglés; se añade al prompt del director que la petición del cliente puede venir en `es`, `en` o `ca` | RF-I13 |

Ejemplo de error con `Accept-Language: en`:
```json
{"error": {"code": "SLOT_TAKEN", "message": "That time slot is already taken. Please choose another one."}}
```
Sin cabecera o con `Accept-Language: fr`:
```json
{"error": {"code": "SLOT_TAKEN", "message": "La franja ya está ocupada. Elige otra."}}
```

### 4.3 Postman
- Añadir la variable `lang` al entorno (`es` por defecto) y la cabecera `Accept-Language: {{lang}}` a nivel de colección.
- Nuevas peticiones: `PATCH /me/profile` con `idioma`, catálogo con `en` y error `SLOT_TAKEN` en `en`.

## 5. Glosario base (extracto)
| Clave | es | en | ca |
|---|---|---|---|
| `nav_inicio` | Inicio | Home | Inici |
| `nav_reservas` | Mis reservas | My bookings | Les meves reserves |
| `nav_perfil` | Mi perfil | My profile | El meu perfil |
| `inicio_nuevo_pedido` | Iniciar nuevo pedido | Start new order | Iniciar una comanda nova |
| `pedido_solicitar` | Solicitar presupuesto | Request a quote | Sol·licitar pressupost |
| `estado_solicitado` | Esperando presupuesto | Awaiting quote | Esperant pressupost |
| `estado_presupuestado` | Presupuesto disponible | Quote available | Pressupost disponible |
| `estado_aceptado` | Pendiente | Pending | Pendent |
| `estado_en_proceso` | En proceso | In progress | En procés |
| `estado_listo` | Listo para recoger | Ready for pickup | A punt per recollir |
| `estado_entregado` | Finalizado | Completed | Finalitzat |
| `estado_rechazado` | Rechazado | Rejected | Rebutjat |
| `estado_cancelado` | Cancelado | Cancelled | Cancel·lat |
| `ia_generando` | Generando tu diseño… | Generating your design… | Generant el teu disseny… |
| `ia_volver_version` | Volver a versión %1$d | Back to version %1$d | Tornar a la versió %1$d |
| `error_SLOT_TAKEN` | La franja ya está ocupada. Elige otra. | That time slot is already taken. Please choose another one. | La franja ja està ocupada. Tria'n una altra. |
| `error_red` | No hay conexión. Inténtalo de nuevo. | No connection. Please try again. | No hi ha connexió. Torna-ho a provar. |

El glosario completo vive en los propios ficheros de recursos; esta tabla fija el vocabulario para que las dos apps digan lo mismo.

## 6. Estrategia de Pruebas
- **Test de claves (las tres piezas):** compara las claves de `es` con las de `en` y `ca` y falla si falta alguna o sobra alguna (RNF-I02, LC-I02). En Android, además, `lint` con `MissingTranslation` como error.
- **API (`pytest`):** `Accept-Language: en` devuelve el `message` en inglés; `fr` y sin cabecera devuelven español; el `code` es el mismo en todos los casos; el catálogo devuelve la traducción o el español; una notificación se crea en el idioma del destinatario; `PATCH /me/profile` rechaza `idioma: "fr"`.
- **Móvil:** test de `EstadoPedidoUi` y `ErrorMapper` en los tres idiomas (con `Robolectric` y `@Config(qualifiers = "en")`); prueba manual de textos largos en botones y chips.
- **Escritorio (xUnit):** test de claves que compara `Strings.resx` con `Strings.en.resx` y `Strings.ca.resx`; test de `EstadoPedidoUi` en las tres culturas; test de que `EvolveClient` envía `Accept-Language`.
