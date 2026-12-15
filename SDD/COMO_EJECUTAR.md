# Cómo ejecutar EVOLVE

## 1. Base de datos (obligatorio)
Con **XAMPP arrancado** (MariaDB 10.4+) o MySQL 8.

Desde la **carpeta raíz del proyecto** (`evolve/`), en Windows con XAMPP:

```bat
cmd /c "\"C:\xampp\mysql\bin\mysql.exe\" -u root -p < \"evolve-api\sql\evolve_bbdd.sql\""
```

Cuando pida la contraseña, pulsa **Enter** (root de XAMPP suele ir sin contraseña).

Alternativas:
```
mysql -u root -p < evolve-api/sql/evolve_bbdd.sql
```
O en MySQL Workbench: *File → Open SQL Script* → `evolve-api/sql/evolve_bbdd.sql` y ejecutar el script entero.

El script **borra y recrea** la base `evolve` con el esquema v3 y datos de prueba.
El fichero de tests `evolve-api/tests/sqlite_schema.py` convierte ese mismo SQL a SQLite para `pytest` (no hace falta cargarlo a mano).

## 2. API (obligatorio)
Dentro de `evolve-api/`:
```
python -m venv .venv
.venv\Scripts\activate            (Linux/macOS: source .venv/bin/activate)
pip install -r requirements.txt
copy .env.example .env            (Linux/macOS: cp .env.example .env)
```
Editar `DATABASE_URL` en `.env` (y comprobar `MAX_UPLOAD_MB=10`) (`mysql://usuario:contraseña@localhost:3306/evolve`) y después:
```
flask --app run seed-storage                 # archivos de muestra de los datos de prueba
flask --app run run --port 8000 --debug      # API en http://localhost:8000/api/v1
```
Comprobar que responde: `GET http://localhost:8000/api/v1/services`.

## 3. Worker de IA (para el Estudio IA)
En otra terminal, dentro de `evolve-api/`:
```
flask --app run ai-worker          # se queda escuchando
```
Con `AI_PROVIDER=demo` no se llama a ninguna API externa. Para Gemini: `AI_PROVIDER=gemini` y `GEMINI_API_KEY` de Google AI Studio en el `.env` (nunca en la app).

## 4. App móvil (Android Studio)
1. **File → Open** → carpeta `movil/`.
2. Si falla la sincronización por JDK: Settings → Build Tools → Gradle → Gradle JDK → 17 o 21.
3. En `local.properties`: `evolve.serverUrl=http://10.0.2.2:8000/api/v1/` (emulador) o la IP del portátil (móvil físico en la misma Wi-Fi).
4. Run en un emulador o móvil Android. Para probar otro idioma: Ajustes del emulador → Sistema → Idiomas, o Mi perfil › Idioma.

## 5. Panel de escritorio
Abrir `escritorio/Evolve.Escritorio.sln` en Visual Studio 2022 (con .NET 8) y pulsar Iniciar, o desde una terminal: `dotnet run --project escritorio/Evolve.Escritorio`. Por defecto usa `http://localhost:8000/api/v1/`; para otra dirección, define la variable de entorno `EVOLVE_API_URL`.

## 6. Usuarios de prueba
Contraseña de todos: `Evolve2026!`
| Rol | Email |
|---|---|
| Administrador | daniel@evolve.test |
| Jefe de taller (recepción) | javier@evolve.test |
| Empleado | andrea@evolve.test |
| Cliente | alex@correo.test |

## 7. Probar el flujo completo
1. Móvil (cliente): registrarse → Iniciar nuevo pedido → vehículo, fotos, modificaciones (Previsualizar con IA) y franja → Enviar.
2. Panel (jefe de taller): Pedidos → Solicitudes nuevas → aceptar → preparar y enviar presupuesto.
3. Móvil: Mis reservas → aceptar presupuesto.
4. Panel: asignar responsable → Programado. Panel (empleado): En proceso → Listo → Entregado.
5. Móvil: comprobar cada estado → pagar (simulado) → valorar.
6. Repetir con la app y el panel en inglés y en catalán.

## 8. Pruebas automáticas
- API: `pytest` dentro de `evolve-api/` (no necesita MySQL).
- Postman: importar `postman/EVOLVE_API.postman_collection.json` y el entorno Local, poner `EXPOSE_RESET_TOKEN=true` en `.env` y *Run collection* (133/133 con la BD recién cargada).
- Móvil: `./gradlew test` (Windows: `gradlew.bat test`) y `./gradlew lint`.
- Escritorio: `dotnet test escritorio/` (o el Explorador de pruebas de Visual Studio).
