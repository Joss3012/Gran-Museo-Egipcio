# Cómo ejecutar el proyecto (paso a paso)

Guía para abrir y ejecutar el Gran Museo Egipcio en otra computadora con Windows.

## 1. Requisito: Java 17

Solo necesitas **Java 17 (JDK)**. Maven **no** hace falta, porque el proyecto trae `mvnw.cmd`, que lo descarga solo la primera vez.

1. Descarga e instala **Eclipse Temurin 17 (JDK)** desde https://adoptium.net/es/temurin/releases/?version=17. En el instalador marca **«Set JAVA_HOME variable»** y **«Add to PATH»**.
2. Abre una **nueva** terminal (PowerShell) y comprueba:

   ```powershell
   java -version
   ```

   Debe decir `17`. Si sale otra versión o «no se reconoce», reinicia la terminal o la computadora.

## 2. Descomprimir el ZIP

Descomprime `gran-museo-egipcio.zip` en una carpeta **sin tildes ni espacios raros**, por ejemplo `C:\proyectos\gran-museo-egipcio`.

## 3. Crear el archivo `.env` (datos de la base)

El ZIP **no** trae contraseñas, por seguridad. Sin este archivo la aplicación no arranca: falla al no encontrar `DB_URL`.

1. En la carpeta del proyecto, copia `.env.example` y renombra la copia a **`.env`**.

   ```powershell
   Copy-Item .env.example .env
   ```

2. Ábrelo y completa los valores. Tienes dos opciones:

   **Opción A, usar la misma base en la nube (Neon).** Es la más fácil. Pide al dueño del proyecto los valores de `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` **por un mensaje privado**, nunca en un grupo ni en el repositorio, y pégalos.

   **Opción B, usar tu propio PostgreSQL local.**
   1. Instala PostgreSQL 13 o superior.
   2. Crea una base vacía llamada `gran_museo_egipcio`.
   3. Ejecuta el script completo `database/esquema.sql` sobre ella, con pgAdmin (Query Tool) o con `psql -d gran_museo_egipcio -f database/esquema.sql`.
   4. En el `.env` pon:

      ```
      DB_URL=jdbc:postgresql://localhost:5432/gran_museo_egipcio
      DB_USERNAME=postgres
      DB_PASSWORD=tu_clave_de_postgres
      ```

3. Las líneas `MUSEO_*` crean tres cuentas de prueba al arrancar: administrador, empleado y cliente. Cambia las contraseñas; deben tener al menos 8 caracteres.

## 4. Ejecutar

Desde la carpeta del proyecto, en PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

La **primera vez** tarda varios minutos, porque descarga Maven y las librerías. Está listo cuando aparece `Started MuseoApplication`.

Abre en el navegador:

- Home: http://localhost:8080/
- Iniciar sesión: http://localhost:8080/login, con los correos y claves que pusiste en `.env`.

Para detenerla, pulsa `Ctrl + C` en la terminal.

### Desde VS Code

1. Abre la carpeta del proyecto (File → Open Folder).
2. Instala el **Extension Pack for Java** si VS Code lo sugiere.
3. Abre `src/main/java/com/museo/egipcio/MuseoApplication.java` y pulsa **Run**, encima de `main`.

El `.env` se lee igual.

## 5. Problemas frecuentes

| Síntoma | Causa | Solución |
| --- | --- | --- |
| Cientos de avisos amarillos «Null type safety» en *Problems* | Análisis opcional de la extensión Java de VS Code. **No son errores** | Ya viene desactivado en `.vscode/settings.json`. Si siguen apareciendo: `Ctrl+Shift+P` → «Java: Clean Java Language Server Workspace» → Restart |
| `Could not resolve placeholder 'DB_URL'` | Falta el archivo `.env` o está mal nombrado (por ejemplo `.env.txt`) | Repite el paso 3. En el Explorador activa «Ver → Extensiones de nombre de archivo» |
| `Connection refused` / `password authentication failed` | Datos de la base incorrectos o PostgreSQL apagado | Revisa `DB_URL`, el usuario y la clave en `.env` |
| `Schema-validation: missing table` | La base está vacía | Ejecuta `database/esquema.sql` (opción B) |
| `Port 8080 was already in use` | Otra aplicación usa el puerto | Ciérrala, o ejecuta `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"` |
| `JAVA_HOME is not defined` / versión distinta de 17 | Java no instalado o no configurado | Repite el paso 1 y abre una terminal nueva |

## 6. Pruebas y WAR (opcional)

```powershell
.\mvnw.cmd clean verify    # ejecuta las pruebas (usan una base en memoria) y genera target\gran-museo-egipcio.war
```
