# Especificación: Multiidioma ("EVOLVE")

## 1. Contexto y Objetivo
EVOLVE se diseña y se escribe en español, pero el taller atiende a clientes que prefieren otros idiomas y el personal puede no trabajar siempre en castellano. El objetivo es que la app móvil, el panel de escritorio y los textos que genera la API (errores, notificaciones, correos) se puedan usar en varios idiomas **sin tocar la lógica**, con el español como idioma principal, por defecto y de respaldo.

Este spec es transversal: se aplica a todas las pantallas del spec 001 desde el primer día, para no tener que reescribir textos al final.

## 2. Idiomas
| Código | Idioma | Papel |
|---|---|---|
| `es` | Español (España) | Principal, por defecto y de respaldo. Es el idioma en el que se escribe primero todo texto nuevo. |
| `en` | Inglés | Segundo idioma |
| `ca` | Catalán | Tercer idioma |

Decidido el 03/12/2026: español (principal), inglés y catalán. La solución permite añadir más idiomas solo con un fichero de traducción nuevo.

## 3. Historias de Usuario
- **HU-01:** Como cliente, quiero que la app aparezca en el idioma de mi móvil si está disponible, y en español si no.
- **HU-02:** Como cliente, quiero poder cambiar el idioma desde mi perfil y que se mantenga la próxima vez que abra la app.
- **HU-03:** Como cliente, quiero recibir las notificaciones y los correos en mi idioma.
- **HU-04:** Como empleado del taller, quiero elegir el idioma del panel de escritorio.
- **HU-05:** Como desarrollador, quiero que añadir un idioma consista en añadir un fichero de traducción, sin cambiar el código.

## 4. Requisitos Funcionales (Notación EARS)
- **RF-I01 (Idioma inicial):** CUANDO la app móvil se abra por primera vez, ENTONCES el sistema usará el idioma del dispositivo si es `es`, `en` o `ca`, y español en cualquier otro caso.
- **RF-I02 (Cambio de idioma en el móvil):** CUANDO el cliente elija un idioma en Mi perfil › Idioma, ENTONCES el sistema cambiará al momento todos los textos de la app sin cerrar sesión, guardará la elección en el dispositivo y la enviará a la API (`PATCH /me/profile` con `idioma`).
- **RF-I03 (Idioma de la cuenta):** CUANDO el usuario inicie sesión en un dispositivo nuevo, ENTONCES el sistema aplicará el idioma guardado en su cuenta (`usuarios.idioma`).
- **RF-I04 (Cambio de idioma en el panel):** CUANDO un empleado elija un idioma en el selector del panel (Configuración › Idioma y menú del usuario en la Topbar), ENTONCES el panel cambiará todos sus textos y guardará la elección en su cuenta.
- **RF-I05 (Textos sin traducir):** SI falta la traducción de un texto en el idioma elegido, ENTONCES el sistema mostrará el texto en español, nunca la clave ni un hueco vacío.
- **RF-I06 (Idioma en la API):** CUANDO una app llame a la API, ENTONCES enviará la cabecera `Accept-Language` con el idioma activo, y la API devolverá en ese idioma el campo `message` de los errores. SI la cabecera falta o pide un idioma no admitido, ENTONCES la API responderá en español.
- **RF-I07 (Códigos estables):** EL SISTEMA DEBE mantener sin traducir los códigos internos: valores de estado (`solicitado`, `en_proceso`…), códigos de error (`SLOT_TAKEN`…), tipos de notificación, ángulos y nombres de campo JSON. Las apps traducen la etiqueta a partir del código con sus propios recursos.
- **RF-I08 (Errores en las apps):** CUANDO la API devuelva un error, ENTONCES la app mostrará el texto de su propio recurso para ese `code` (por ejemplo `error_SLOT_TAKEN`); solo si no existe usará el `message` recibido.
- **RF-I09 (Catálogo traducible):** CUANDO la app pida el catálogo (tipos de modificación y servicios), ENTONCES la API devolverá el nombre y la descripción en el idioma pedido si hay traducción, y en español si no.
- **RF-I10 (Notificaciones y correos):** CUANDO la API cree una notificación o envíe un correo (recuperar contraseña, cambio de estado), ENTONCES lo redactará en el idioma de la cuenta del destinatario.
- **RF-I11 (Formatos regionales):** El sistema mostrará fechas, horas, números e importes con el formato del idioma activo (por ejemplo, `15/12/2026` y `1.899,70 €` en `es`/`ca`; `15/12/2026` y `€1,899.70` en `en`). La API siempre envía y recibe fechas en ISO 8601 y los importes como decimales con punto.
- **RF-I12 (Contenido escrito por personas):** El sistema NO traducirá los textos que escriben los usuarios (descripción del pedido, notas, motivos de rechazo, comentarios de valoración): se muestran tal cual.
- **RF-I13 (IA y otros idiomas):** CUANDO el cliente escriba la petición de diseño en cualquiera de los idiomas admitidos, ENTONCES la IA la interpretará igual. El plan interno y los prompts que la API manda al modelo de imagen se generan siempre en inglés, para obtener resultados más estables.

## 5. Requisitos No Funcionales
- **RNF-I01 (Sin textos fijos):** Ningún texto visible se escribe dentro del código. Todo sale de los recursos de traducción (`strings.xml` en Android, ficheros por idioma en el panel, catálogo de mensajes en la API).
- **RNF-I02 (Español primero):** Todo texto nuevo se añade primero en español; una pantalla no se da por terminada hasta tener las claves en los tres idiomas.
- **RNF-I03 (Diseño que admite textos largos):** Botones, chips y etiquetas de estado deben admitir textos hasta un 30 % más largos que en español (el inglés suele ser más corto, el catalán similar), con salto de línea o recorte con puntos suspensivos, nunca solapes.
- **RNF-I04 (Rendimiento):** Cambiar de idioma no requiere volver a descargar datos de pedidos; solo se recargan los textos.

## 6. Casos Límite
- **LC-I01:** El móvil está en francés → la app se muestra en español y el selector marca "Español".
- **LC-I02:** Se añade una pantalla nueva y falta una clave en `ca` → se muestra el texto en español y el test de claves (plan, sección 6) falla para avisar.
- **LC-I03:** Un servicio del catálogo no tiene traducción al inglés → se muestra su nombre en español.
- **LC-I04:** El cliente cambia el idioma con un diseño de IA generándose → el trabajo sigue; solo cambia el texto del estado.
- **LC-I05:** Un empleado con el panel en catalán ve un pedido de un cliente que escribió en inglés → la descripción aparece en inglés, tal cual (RF-I12), y la interfaz en catalán.

## 7. Fuera de Alcance
- Traducción automática del contenido que escriben los usuarios.
- Idiomas que se escriben de derecha a izquierda.
- Traducir los informes CSV (las cabeceras se generan en el idioma de quien los pide, pero los datos no se traducen).

## 8. Criterios de Finalización
- Todas las pantallas del spec 001 se pueden usar en `es`, `en` y `ca`.
- El test de claves confirma que no falta ninguna traducción en ningún idioma.
- La API responde los mensajes de error y crea las notificaciones en el idioma pedido, con respaldo en español.

## 9. Decisiones cerradas (03/12/2026)
- **Idiomas:** español (principal), inglés y catalán.
- **Revisión de traducciones:** la hace el equipo con ayuda de IA. Cada texto nuevo lo escribe en español quien hace la tarea; la IA propone el inglés y el catalán, y otro miembro del equipo lo revisa en la Pull Request antes de fusionar.
