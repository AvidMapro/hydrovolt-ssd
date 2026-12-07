# AGENTS.md — Contrato de Ingeniería y Reglas para Agentes IA (HydroVolt-SSD)

Proyecto académico **HydroVolt-SSD** — Universidad Central del Ecuador (FICA – Marcos de Desarrollo).
Escenario ficticio obligatorio: **Planta Agroindustrial Lácteos del Pichincha S.A.** (Quito, RUC ficticio `1799999999001`).

---

## 1. Reglas de Código Mínimo (Estilo Ponytail modo `full`, nunca `ultra`)

Antes de escribir una sola línea nueva, responde en orden:
1. **¿Tiene que existir?** Si no aporta directamente al requisito funcional/no funcional asignado al sprint, no lo crees.
2. **¿Ya está en el proyecto?** Reutiliza entidades, repositorios, DTOs, helpers y la plantilla `templates/layout/base.html`.
3. **¿Lo resuelve Java 21 / Spring / HTML5 nativo?** Usa `record`, `BigDecimal`, `java.time`, `RestClient`, Bean Validation, Bootstrap 5 y `fetch()` nativo antes de introducir dependencias externas.
4. **Métodos cortos sin recortar rigor:** Mantén la complejidad ciclomática **< 15** por método extrayendo helpers privados claros, pero **NUNCA** recortes validaciones de entrada, seguridad (BCrypt/CSRF/RBAC), `@Transactional` ni pruebas unitarias (`ultra` está prohibido).

---

## 2. Regla de Precedencia Arquitectónica (SRS v2.0)

La arquitectura por capas bajo `ec.edu.uce.hydrovolt` **NUNCA** puede fusionarse, saltarse ni eliminarse:
- `controller` → recibe peticiones HTTP, valida DTOs y delega a `service`. No contiene reglas de negocio ni accede a `repository`.
- `service` / `service.impl` → contiene las reglas de negocio, cálculos y transacciones (`@Transactional`).
- `repository` → interfaces `JpaRepository` con métodos derivados o JPQL.
- `model` / `model.enums` → entidades JPA con getters/setters explícitos.
- `dto` → objetos inmutables Java 21 `record` con validaciones Jakarta.
- `config` → configuración de Spring Security, `RestClient` y filtro API Key IoT.
- `exception` → excepciones de dominio y `GlobalExceptionHandler`.

---

## 3. Reglas Técnicas Innegociables

- **Java 21 estándar — PROHIBIDO Lombok:** cero anotaciones `@Data`, `@Getter`, `@Setter`, `@Builder`, etc., y cero dependencia `lombok` en `pom.xml`.
- **DTOs como `record` de Java 21:** todos los paquetes `dto.*` usan `public record`.
- **CERO SQL nativo:** prohibido `nativeQuery = true` y `JdbcTemplate` en repositorios; usar únicamente Spring Data JPA / JPQL.
- **Base de datos PostgreSQL 16 con Flyway y `spring.jpa.hibernate.ddl-auto=validate`:** todo cambio de esquema va en una nueva migración `V{N}__*.sql` sin editar migraciones ya aplicadas (`V1`, `V2`).
- **Frontend sin Node.js ni jQuery:** HTML5 + Thymeleaf + Bootstrap 5 (CDN) + Chart.js (CDN) + Fetch API nativo.
- **Dinero y precisión (RNF-05):** todo cálculo monetario usa `BigDecimal` con escala `2` y `RoundingMode.HALF_UP`.
- **Calidad SonarQube (RNF-05):** calificación **A** en mantenibilidad, fiabilidad y seguridad, complejidad ciclomática `< 15` por método, duplicación `< 3 %`.
- **Escenario ficticio obligatorio:** usar exclusivamente **Planta Agroindustrial Lácteos del Pichincha S.A.** (RUC `1799999999001`). Nunca usar nombres de empresas reales ni nombres descartados de versiones previas.

---

## 4. Regla de Oro de Negocio (100 % Inviolable — RNF-03)

> **NINGÚN área con `prioridad == PrioridadArea.P1` o `esCadenaFrio == true` puede marcarse como `apagada = true` bajo ninguna circunstancia.**

Esta invariante se protege simultáneamente en:
1. Validación de dominio en `DeslastreServiceImpl` y `PlantaConfigServiceImpl`.
2. Restricciones `CHECK` en PostgreSQL (`area` y `plan_area` en `V1__init_schema.sql`).
3. Pruebas unitarias obligatorias que verifiquen que P1 nunca es apagada incluso en escenario de `ALERTA_ROJA`.

---

## 5. Matriz Estricta de Propiedad de Archivos (Cero Conflictos de Merge)

Cada integrante trabaja únicamente en sus ramas `feat/<nombre>-*` y solo modifica los archivos asignados a sus módulos. Cambios transversales en archivos compartidos requieren coordinación previa con **Anthony (coordinador)**.

### Andrés (`feat/andres-*`) — Módulos 1 y 7
- **Módulo 1 (Embalses, Open-Meteo, Semáforo — RF-01, RF-02, RF-03):**
  - `model/Embalse.java`, `model/CurvaAlturaVolumen.java`, `model/ReglaSemaforo.java`, `model/LecturaEmbalse.java`
  - `repository/EmbalseRepository.java`, `repository/CurvaAlturaVolumenRepository.java`, `repository/ReglaSemaforoRepository.java`, `repository/LecturaEmbalseRepository.java`
  - `dto/embalse/**`
  - `service/EmbalseService.java`, `service/OpenMeteoClient.java`, `service/SemaforoService.java` y sus `service/impl/*`
  - `controller/EmbalseController.java`
  - `templates/embalses/**`
- **Módulo 7 (Seguridad, Roles, Auditoría — RF-11, RNF-02):**
  - `model/Usuario.java`, `model/RegistroAcceso.java`, `model/Auditoria.java`
  - `repository/UsuarioRepository.java`, `repository/RegistroAccesoRepository.java`, `repository/AuditoriaRepository.java`
  - `dto/seguridad/**`
  - `service/UsuarioService.java`, `service/AuditoriaService.java`, `service/RegistroAccesoService.java` y sus `service/impl/*`
  - `controller/AuthController.java`, `controller/UsuarioController.java`, `controller/AuditoriaController.java`
  - `config/SecurityConfig.java`
  - `templates/auth/**`, `templates/usuarios/**`, `templates/auditoria/**`, `templates/error/403.html`

### Anthony (`feat/anthony-*`) — Base de Datos + Módulos 2, 3 y 4
- **Persistencia y Migraciones:** `src/main/resources/db/migration/**`, `docker-compose.yml`
- **Módulo 2 (Catálogo de Equipos — RF-04):**
  - `model/Generador.java`, `model/Ups.java`
  - `repository/GeneradorRepository.java`, `repository/UpsRepository.java`
  - `dto/catalogo/**`
  - `service/CatalogoEquiposService.java`, `service/impl/CatalogoEquiposServiceImpl.java`
  - `controller/CatalogoController.java`
  - `templates/catalogo/**`
- **Módulo 3 (Configuración de Planta y Áreas P1–P4 — RF-05):**
  - `model/Planta.java`, `model/Area.java`
  - `repository/PlantaRepository.java`, `repository/AreaRepository.java`
  - `dto/planta/**`
  - `service/PlantaConfigService.java`, `service/impl/PlantaConfigServiceImpl.java`
  - `controller/PlantaController.java`
  - `templates/planta/**`
- **Módulo 4 (Telemetría IoT Simulada — RF-06):**
  - `model/LecturaConsumo.java`, `model/LecturaConsumoArea.java`, `model/AnomaliaLectura.java`
  - `repository/LecturaConsumoRepository.java`, `repository/LecturaConsumoAreaRepository.java`, `repository/AnomaliaLecturaRepository.java`
  - `dto/telemetria/**`
  - `service/TelemetriaService.java`, `service/impl/TelemetriaServiceImpl.java`
  - `controller/MonitorTelemetriaController.java`, `controller/TelemetriaRestController.java`
  - `config/IotApiKeyFilter.java`
  - `templates/telemetria/**`
  - `simulators/iot_simulator.py`

### Alejandra (`feat/alejandra-*`) — Layout Base + Módulos 5 y 6 + Calidad SonarQube
- **Layout compartido y Dashboard:**
  - `templates/layout/base.html`, `templates/dashboard/index.html`, `static/css/hydrovolt.css`
  - `controller/DashboardController.java`
- **Módulo 5 (Autonomía y Plan de Deslastre — RF-07, RF-08):**
  - `model/PlanApagado.java`, `model/PlanArea.java`
  - `repository/PlanApagadoRepository.java`, `repository/PlanAreaRepository.java`
  - `dto/simulacion/**`
  - `service/AutonomiaService.java`, `service/DeslastreService.java` y sus `service/impl/*`
  - `controller/SimulacionController.java`
  - `templates/simulacion/**`
- **Módulo 6 (Hoja de Ruta, Costos, Pagos e Historial — RF-09, RF-10, RF-12):**
  - `model/OrdenDiesel.java`, `repository/OrdenDieselRepository.java`
  - `dto/pedido/**`
  - `service/HojaRutaCostosService.java`, `service/PedidoDieselService.java`, `service/PasarelaPagoClient.java`, `service/HistorialSimulacionService.java` y sus `service/impl/*`
  - `controller/PedidoDieselController.java`, `controller/HistorialController.java`
  - `templates/pedidos/**`, `templates/historial/**`
  - `simulators/payment_gateway_mock.py`
- **Calidad:** coordinación del Quality Gate en SonarQube al cierre de cada sprint.

---

## 6. Regla de Pruebas Unitarias

Toda lógica nueva que contenga:
- Cálculos físicos o energéticos (interpolación de embalses, autonomía UPS/diésel, % carga),
- Cálculos monetarios (`BigDecimal` escala 2),
- Reglas de seguridad (BCrypt, bloqueo por 5 intentos, RBAC, filtro API Key), o
- Ramas condicionales de decisión (semáforo, anomalías IoT, deslastre P4→P3→P2→P1, pasarela de pagos)

**DEBE** incluir pruebas unitarias con **JUnit 5 + Mockito** bajo `src/test/java/ec/edu/uce/hydrovolt/` cubriendo casos nominales, bordes y fallos.
