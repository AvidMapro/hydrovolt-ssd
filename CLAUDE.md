# CLAUDE.md — Instrucciones para Claude Code

Antes de leer, editar o generar cualquier archivo en este repositorio, **DEBES**:

1. Leer íntegramente `AGENTS.md`, `docs/SPEC.md` y `docs/SPRINTS.md`.
2. Respetar estrictamente la **matriz de propiedad de archivos** de `AGENTS.md` según el integrante/rama activa (`feat/andres-*`, `feat/anthony-*`, `feat/alejandra-*`). No modifiques archivos de otro integrante sin autorización explícita del usuario.
3. Cumplir todas las reglas técnicas innegociables:
   - Java 21 puro (**PROHIBIDO Lombok**; usa `record` para DTOs y getters/setters explícitos en entidades).
   - **PROHIBIDO SQL nativo** (`nativeQuery = true`, `JdbcTemplate`); solo Spring Data JPA / JPQL.
   - PostgreSQL 16 + Flyway + `spring.jpa.hibernate.ddl-auto=validate`.
   - Frontend sin Node.js ni jQuery (Thymeleaf + Bootstrap 5 CDN + Chart.js CDN + Fetch API).
   - `BigDecimal` con escala 2 y `RoundingMode.HALF_UP` para todo monto en USD.
   - Regla de oro: **ningún área P1 o con `esCadenaFrio == true` puede marcarse como `apagada = true`**.
   - Escenario único: **Planta Agroindustrial Lácteos del Pichincha S.A.** (RUC `1799999999001`).
4. Verificar siempre al finalizar con `mvn clean test` y mantener la cobertura JaCoCo y la calidad exigida por SonarQube (nota A, complejidad < 15, duplicación < 3 %).
