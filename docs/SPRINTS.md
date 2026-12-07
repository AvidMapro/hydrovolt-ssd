# SPRINTS.md — Plan de Ejecución por Sprints (7 dic 2026 – 31 ene 2027)

Equipo de desarrollo (UCE – FICA):
- **Andrés Lanchimba** (`feat/andres-*`): Arquitectura + Módulos 1 y 7
- **Anthony Manangón** (`feat/anthony-*`, Coordinador): PostgreSQL/Flyway + Módulos 2, 3 y 4
- **Alejandra Salas** (`feat/alejandra-*`, Líder de Calidad): Layout base + Módulos 5 y 6 + SonarQube

---

## Fase 0 — Repositorio Base Congelado (7 dic 2026)
- Estructura completa por capas en `ec.edu.uce.hydrovolt` (17 entidades, 17 repositorios sin SQL nativo, 20 DTOs `record`, 15 servicios stub, 12 controladores).
- Migraciones Flyway `V1__init_schema.sql` (17 tablas + índices) y `V2__seed_data.sql` (Lácteos del Pichincha S.A., 9 áreas = 180 kW, Mazar/Amaluza, usuarios BCrypt).
- Docker Compose (`postgres:16-alpine`, `sonarqube:lts-community`), CI/CD GitHub Actions, simuladores Python y tests de arranque/semilla en verde (`mvn clean test`).

---

## Sprint 1 (7 dic 2026 – 20 dic 2026): Base Segura, Catálogos y Embalses
- **Andrés (`feat/andres-sprint1-seguridad-embalses`):**
  - Autenticación completa en `SecurityConfig`, bloqueo temporal tras 5 intentos fallidos (`10 min`), registro en `registro_acceso` y bitácora `auditoria` (RF-11).
  - CRUD de usuarios con validación >= 8 caracteres y vista `/usuarios` y `/auditoria`.
  - Carga manual/CSV de embalses + interpolación lineal sobre `curva_altura_volumen` (RF-01).
- **Anthony (`feat/anthony-sprint1-catalogo-planta`):**
  - CRUD de generadores y UPS con validaciones de rango y bloqueo de eliminación si está en uso (RF-04).
  - Configuración de `Planta Agroindustrial Lácteos del Pichincha S.A.` y CRUD de áreas P1–P4 con validación de cadena de frío y sobrecarga P1 (RF-05).
- **Alejandra (`feat/alejandra-sprint1-layout-autonomia`):**
  - Refinamiento de `templates/layout/base.html` y `dashboard/index.html`.
  - Implementación de `AutonomiaServiceImpl`: cálculo UPS y curva de consumo diésel por interpolación lineal 50/75/100 % con pruebas unitarias verificando el Apéndice A (RF-07).
- **Cierre Sprint 1:** PRs hacia `develop`, validación de `mvn clean verify` y primer análisis SonarQube.

---

## Sprint 2 (21 dic 2026 – 3 ene 2027): Clima, Semáforo, Telemetría IoT y Deslastre
- **Andrés (`feat/andres-sprint2-clima-semaforo`):**
  - Integración `OpenMeteoClientImpl` con timeout 3 s y fallback promedio de las últimas 5 lecturas (`lluvia_estimada = true`) (RF-02).
  - `SemaforoServiceImpl`: clasificación contra `regla_semaforo`, tendencia de lluvia (<15 mm / >=50 mm) y vista `/embalses` (RF-03).
- **Anthony (`feat/anthony-sprint2-telemetria-iot`):**
  - `TelemetriaServiceImpl` + `TelemetriaRestController`: ingestión JSON/CSV, validación física, detección de sobrecarga y persistencia en `anomalia_lectura` (RF-06).
  - Monitor gráfico en tiempo real con Chart.js (`templates/telemetria/monitor.html`) y pruebas con `simulators/iot_simulator.py` (>10 000 registros).
- **Alejandra (`feat/alejandra-sprint2-deslastre`):**
  - `DeslastreServiceImpl`: algoritmo de apagado escalonado P4 → P3 → `PENDIENTE_APROBACION_P2` → confirmación Jefe de Planta → `ALERTA_ROJA` con `hora_agotamiento`, garantizando 100 % protección de P1 (RF-08).
  - Vista interactiva `/simulacion` con tabla de áreas y estado en vivo.
- **Cierre Sprint 2:** Pruebas unitarias Mockito en todos los servicios nuevos y verificación SonarQube (calificación A, <3 % duplicación).

---

## Sprint 3 (4 ene 2027 – 17 ene 2027): Hoja de Ruta, Costos, Pagos Simulados e Historial
- **Andrés (`feat/andres-sprint3-auditoria-hardening`):**
  - Ajustes dinámicos de `regla_semaforo`, filtros de `auditoria` y `registro_acceso`, pruebas de integración de seguridad RBAC/CSRF.
- **Anthony (`feat/anthony-sprint3-rendimiento-iot`):**
  - Paginación de 20 filas en telemetría y anomalías (RNF-01 con >10 000 registros), carga masiva CSV desde vista web y afinamiento de índices.
- **Alejandra (`feat/alejandra-sprint3-costos-pagos-historial`):**
  - `HojaRutaCostosServiceImpl`: secuencia paso a paso para el técnico, comparación de costos diésel vs red (`BigDecimal` escala 2 `HALF_UP`) (RF-09).
  - `PedidoDieselServiceImpl` + `PasarelaPagoClientImpl`: alerta `< 20 %`, validación de capacidad disponible, rollback transaccional si `payment_gateway_mock.py` rechaza (`*0000`) (RF-10).
  - `HistorialSimulacionServiceImpl`: consultas paginadas (20 filas) por planta/rango de fechas y detalle de plan (RF-12).
- **Cierre Sprint 3:** Prueba integral extremo a extremo con ambos simuladores Python activos.

---

## Sprint 4 (18 ene 2027 – 31 ene 2027): Estabilización, Rendimiento, Quality Gate y Entrega Final
- **Todo el equipo (`develop` → `main`):**
  - Verificación de rendimiento RNF-01 (< 1.2 s en 95 % de cálculos/consultas con >= 10 000 registros y 10 usuarios concurrentes).
  - Cumplimiento estricto RNF-03 (100 % de pruebas de protección P1 en verde).
  - Auditoría final SonarQube: calificación **A** en Maintainability, Reliability y Security; complejidad ciclomática **< 15** por método; duplicación **< 3 %**; cobertura JaCoCo validada en CI.
  - Congelamiento de versión `v1.0.0` y sustentación académica FICA – UCE.
