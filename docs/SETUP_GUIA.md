# Guía de Instalación y Arranque para el Equipo — HydroVolt-SSD

Esta guía explica cómo levantar **HydroVolt-SSD** en Windows (o macOS/Linux) tanto con **Docker Desktop** como con **PostgreSQL local**, además de resolver los errores más comunes.

---

## 1. Requisitos previos por integrante

1. **Java 21 (Eclipse Temurin)**
   - Verificar: `java -version` (debe mostrar `21.x`).
   - En Windows: `winget install -e --id EclipseAdoptium.Temurin.21.JDK`
2. **Maven 3.9+**
   - Verificar: `mvn -version`.
3. **Git**
   - Verificar: `git --version`.
4. **Python 3.10+** (solo para los simuladores de telemetría y pagos).
5. **Base de datos PostgreSQL 16+** — elige **UNA** de las dos opciones siguientes (**Opción A** o **Opción B**).

---

## 2. Base de datos: Elige Opción A (Docker) u Opción B (PostgreSQL local)

### Opción A: Usar Docker Desktop (recomendada)

1. **Instalar Docker Desktop en Windows:**
   ```powershell
   winget install -e --id Docker.DockerDesktop
   ```
   - Al terminar, **reinicia Windows** si te lo pide (para habilitar WSL 2) y abre **Docker Desktop** hasta que el ícono indique *"Engine running"*.
   - Abre una nueva terminal PowerShell y verifica: `docker --version`.

2. **¡Cuidado con el puerto `5432`!**
   Si ya tienes PostgreSQL instalado en Windows, estará ocupando el puerto `5432`. Antes de levantar Docker, detén el servicio local de PostgreSQL (en PowerShell como Administrador):
   ```powershell
   Stop-Service postgresql-x64-18
   ```
   *(El nombre del servicio puede variar según tu versión, por ejemplo `postgresql-x64-16` o `postgresql-x64-17`.)*

3. **Levantar PostgreSQL en Docker:**
   ```powershell
   docker compose up -d postgres
   ```
   Verifica que esté `healthy`:
   ```powershell
   docker compose ps
   ```

---

### Opción B: Usar PostgreSQL instalado localmente (sin Docker)

Si ya tienes PostgreSQL corriendo en el puerto `5432` (por ejemplo `D:\POstgress` o `C:\Program Files\PostgreSQL\16`), **no necesitas Docker** para correr la aplicación:

1. **Crear el usuario y la base de datos** ejecutando [scripts/init_local_db.sql](../scripts/init_local_db.sql) con `psql` (te pedirá la contraseña de tu usuario `postgres`):
   ```powershell
   psql -U postgres -h localhost -p 5432 -f scripts/init_local_db.sql
   ```
   *(Si `psql` no está en tu `PATH`, usa la ruta completa, p. ej. `& "D:\POstgress\bin\psql.exe" -U postgres -h localhost -p 5432 -f scripts/init_local_db.sql`, o ejecuta las 3 líneas de `scripts/init_local_db.sql` desde **pgAdmin 4**).*

2. **Alternativa si creaste la BD manualmente con tu usuario `postgres`:**
   No necesitas modificar `application.properties`. Configura las variables de entorno en PowerShell antes de arrancar:
   ```powershell
   $env:HYDROVOLT_DB_USER = "postgres"
   $env:HYDROVOLT_DB_PASS = "TU_CLAVE_DE_POSTGRES"
   # Si usaste otro nombre de BD distinto a hydrovolt_db:
   # $env:HYDROVOLT_DB_URL = "jdbc:postgresql://localhost:5432/tu_base"
   mvn spring-boot:run
   ```

---

## 3. Compilar, probar y arrancar la aplicación

Una vez lista la base de datos (por Opción A o Opción B):

```powershell
mvn clean test
mvn spring-boot:run
```

- Al arrancar `mvn spring-boot:run`, **Flyway** aplicará automáticamente `V1__init_schema.sql` y `V2__seed_data.sql` y Hibernate validará las 17 tablas (`ddl-auto=validate`).
- Abre en tu navegador: `http://localhost:8080`
- Credenciales semilla:
  - **Administrador (`ADMIN`):** `admin` / `Admin2026!`
  - **Jefe de Planta (`JEFE_PLANTA`):** `jefe.planta` / `Planta2026!`

---

## 4. Simuladores externos (opcional en Fase 0, obligatorios desde Sprint 2/3)

En terminales separadas desde `D:\hydrovolt-ssd`:

- **Simulador IoT (RF-06):**
  ```powershell
  python simulators/iot_simulator.py --modo continuo --url http://localhost:8080/api/v1/telemetria --api-key hydrovolt-iot-dev-key
  ```
- **Mock de Pasarela de Pagos (RF-10, puerto 8081):**
  ```powershell
  python simulators/payment_gateway_mock.py
  ```

---

## 5. SonarQube local (cierre de sprint — requiere Docker)

```powershell
docker compose --profile sonar up -d sonarqube
```
Espera ~1 minuto a que levante `http://localhost:9000`, genera un token de proyecto y ejecuta:
```powershell
mvn clean verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=TU_TOKEN
```

---

## 6. Solución de errores frecuentes

| Error | Causa | Solución |
| --- | --- | --- |
| `docker: El término "docker" no se reconoce...` | Docker Desktop no está instalado o no se reinició la terminal tras instalarlo. | Instala Docker Desktop (Opción A) y reinicia PowerShell, **o** usa PostgreSQL local (Opción B). |
| `FATAL: la autentificación password falló para el usuario «hydrovolt»` | Hay un PostgreSQL local escuchando en el puerto `5432`, pero aún no tiene el usuario `hydrovolt` ni la BD `hydrovolt_db`. | Ejecuta `scripts/init_local_db.sql` con `psql` o pgAdmin (Opción B), o detén el servicio local si vas a usar Docker (Opción A). |
| `Port 8080 was already in use` | Ya hay otra instancia de Spring Boot corriendo. | Cierra la terminal anterior o detén el proceso Java en el puerto `8080`. |
