# HydroVolt-SSD

Sistema web de soporte a la decisión energética para la **Planta Agroindustrial Lácteos del Pichincha S.A.** (escenario académico simulado, Quito – RUC `1799999999001`).
Proyecto de la asignatura **Marcos de Desarrollo** — Facultad de Ingeniería y Ciencias Aplicadas (FICA), Universidad Central del Ecuador.

---

## Requisitos del entorno

- **Java 21** (Eclipse Temurin recomendado)
- **Maven 3.9+**
- **Docker & Docker Compose** (para PostgreSQL 16 y SonarQube)
- **Python 3.10+** (para simuladores externos, sin paquetes externos)

---

## Arranque rápido

> **¿Primera vez en el proyecto o sin Docker?** Consulta la guía paso a paso para todo el equipo en [docs/SETUP_GUIA.md](docs/SETUP_GUIA.md) (incluye instalación de Docker Desktop, configuración con PostgreSQL local sin Docker y solución de errores).

### 1. Base de datos PostgreSQL 16
- **Con Docker:**
```bash
docker compose up -d postgres
```
- **Sin Docker (PostgreSQL local en puerto 5432):**
```powershell
psql -U postgres -h localhost -p 5432 -f scripts/init_local_db.sql
```

### 2. Compilar y ejecutar pruebas unitarias e integración
```bash
mvn clean test
```

### 3. Levantar la aplicación Spring Boot
```bash
mvn spring-boot:run
```
Acceso web: `http://localhost:8080`

Credenciales semilla (`V2__seed_data.sql`):
- **Administrador (`ADMIN`):** `admin` / `Admin2026!`
- **Jefe de Planta (`JEFE_PLANTA`):** `jefe.planta` / `Planta2026!`

---

## Simuladores externos (Python 3)

### Simulador de telemetría IoT (RF-06 / RNF-01)
Generar archivo CSV con `10 500` lecturas simuladas:
```bash
python simulators/iot_simulator.py --modo csv --registros 10500
```
Enviar lecturas periódicas JSON al endpoint protegido con `X-API-KEY`:
```bash
python simulators/iot_simulator.py --modo continuo --url http://localhost:8080/api/v1/telemetria --api-key hydrovolt-iot-dev-key
```

### Mock de pasarela de pagos (RF-10)
```bash
python simulators/payment_gateway_mock.py
```
Escucha en `http://127.0.0.1:8081/api/v1/pagos/autorizar` (las tarjetas terminadas en `0000` son rechazadas).

---

## Análisis de calidad con SonarQube (RNF-05)

Levantar SonarQube local (perfil `sonar`):
```bash
docker compose --profile sonar up -d sonarqube
```
Ejecutar pruebas con reporte JaCoCo y análisis SonarQube:
```bash
mvn clean verify sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<TU_TOKEN>
```

---

## Equipo y documentación contractual

- [AGENTS.md](AGENTS.md) — Reglas de ingeniería y matriz de propiedad de archivos.
- [docs/SPEC.md](docs/SPEC.md) — Fórmulas exactas RF-01 a RF-12 y contratos JSON.
- [docs/SPRINTS.md](docs/SPRINTS.md) — Planificación de Sprints 1–4 (Andrés, Anthony, Alejandra).
