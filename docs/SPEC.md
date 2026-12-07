# SPEC.md — Especificación Técnica y Fórmulas (HydroVolt-SSD)

Referencia resumida y normativa del **SRS v2.0** (`Especificacion_de_Requerimientos_HydroVolt_v2.docx`) para implementación SDD.

---

## 1. Escenario Simulado Obligatorio (Apéndice B)

- **Planta:** `Planta Agroindustrial Lácteos del Pichincha S.A.` (Quito, Ecuador)
- **RUC ficticio:** `1799999999001`
- **Generador base:** `Caterpillar C9` — `250 kW` nominales; consumo específico:
  - 50 % carga (`125.0 kW`): `0.0780 gal/kWh`
  - 75 % carga (`187.5 kW`): `0.0720 gal/kWh`
  - 100 % carga (`250.0 kW`): `0.0700 gal/kWh`
- **UPS base:** `APC Smart-UPS SRT` — `10000.00 Wh`, eficiencia `0.92`
- **Tanque:** `300.00 gal` (nivel de crisis inicial semilla: `120.00 gal`)
- **Tarifas referenciales:** Red eléctrica `$0.11 / kWh`, Diésel industrial `$1.80 / gal`
- **Áreas (180 kW totales):**
  - `P1` (Vital / `es_cadena_frio = true` — **70 kW**): Tanques de enfriamiento de leche cruda (`25 kW`), Cuartos fríos de leche y yogur (`30 kW`), Cámaras de frío y maduración de quesos y mantequilla (`15 kW`).
  - `P2` (Crítica — **50 kW**): Línea de pasteurización y homogeneización (`35 kW`), Envasado en marcha y laboratorio de control de calidad (`15 kW`).
  - `P3` (Diferible — **40 kW**): Sistema CIP de lavado de equipos (`20 kW`), Bombas auxiliares, compresores de aire y bodega de empaques (`20 kW`).
  - `P4` (Prescindible — **20 kW**): Oficinas administrativas y comedor (`12 kW`), Iluminación exterior, parqueaderos y climatización administrativa (`8 kW`).

---

## 2. Fórmulas y Reglas por Requisito Funcional

### RF-01: Embalses y días de reserva
- **Rangos de cota operativa:**
  - `Mazar`: `2115.00` a `2153.00` m s.n.m. (`lat = -2.59640`, `lon = -78.62470`).
  - `Amaluza`: `1978.00` a `1991.00` m s.n.m. (`lat = -2.57360`, `lon = -78.59190`).
- **Validaciones:** cota dentro del rango configurado en `curva_altura_volumen` del embalse; `caudal_entrada_m3s >= 0` y `caudal_salida_m3s >= 0`; sin duplicar `(id_embalse, fecha)`.
- **Agua útil (`hm³`):** interpolación lineal sobre `curva_altura_volumen` ordenada por `cota_msnm`:
  $$V(h) = V_1 + \frac{h - h_1}{h_2 - h_1} \cdot (V_2 - V_1)$$
- **Pérdida diaria (`hm³/día`):**
  $$\text{perdidaDiaria} = \frac{(\text{caudalSalida} - \text{caudalEntrada}) \times 86\,400}{1\,000\,000}$$
- **Días de reserva:**
  - Si `caudalEntrada >= caudalSalida` (es decir, `perdidaDiaria <= 0`): **no dividir**, asignar `999.00` días y estado `"Embalse en recuperación (999 días)"`.
  - Si `perdidaDiaria > 0`: `diasReserva = aguaUtil / perdidaDiaria`.

### RF-02: Pronóstico de lluvias (Open-Meteo)
- Petición `GET` a `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&daily=precipitation_sum&forecast_days=7&timezone=America/Guayaquil`.
- **Timeout estricto:** `3000 ms` (`hydrovolt.openmeteo.timeout-ms`).
- **Nominal:** sumar los 7 valores diarios en `lluvia_7d_mm` y guardar `lluvia_estimada = false`.
- **Fallback (timeout, error HTTP o sin red):** calcular el promedio de `lluvia_7d_mm` de las últimas 5 lecturas del embalse en BD (o `0.00` si no existen previas) y guardar `lluvia_estimada = true`.

### RF-03: Semáforo nacional de racionamiento
- Clasificar `diasReserva` contra `regla_semaforo`:
  - `VERDE`: `> 25` días → `0 - 0 h`
  - `AMARILLO`: `15` a `25` días → `3 - 4 h`
  - `NARANJA`: `8` a `14.99` días → `6 - 8 h`
  - `ROJO`: `0` a `7.99` días → `10 - 14 h`
- **Tendencia hidrológica complementaria:**
  - `lluvia_7d_mm < 15.00` → `"Tendencia seca"`
  - `lluvia_7d_mm >= 50.00` → `"Posible recuperación"`
  - En rango `[15.00, 50.00)` → `"Tendencia estable"`

### RF-04 y RF-05: Catálogo y Planta
- **RF-04:** `potencia_kw > 0`; consumos específicos en `[0.0300, 0.1500]` gal/kWh; capacidad UPS `> 0`; eficiencia en `[0.50, 0.99]`; unicidad `(marca, modelo)`; prohibido eliminar equipos en uso por una planta.
- **RF-05:** debe existir al menos 1 área `P1`; toda área con `es_cadena_frio = true` debe ser `P1`; validar que la suma de `consumo_kw` de áreas `P1` no supere `generador.potencia_kw`.

### RF-06: Telemetría IoT simulada y anomalías
- Validar: `consumo_kw >= 0`, `factor_potencia` nulo o en `(0, 1.00]`, `0 <= galones_tanque <= planta.capacidad_tanque_gal`, fecha válida y no duplicada para `(id_planta, fecha_hora)`.
- Si una lectura es inválida/corrupta: **descartar** actualización operativa y persistir el evento en `anomalia_lectura` (`fecha_hora`, `origen` `JSON`/`CSV`, `motivo`, `contenido_recibido`).
- Emitir alerta preventiva en monitor si carga total o suma `P1` supera `generador.potencia_kw`.

### RF-07: Autonomía de UPS y Diésel (Apéndice A verificado)
- **Horas de corte válidas:** `1 <= horasCorte <= 24`.
- **Autonomía UPS (minutos):**
  $$\text{minutosUps} = \left(\frac{\text{capacidadWh} \times \text{eficiencia}}{\text{consumoW}}\right) \times 60$$
  (donde `consumoW = consumoTotalKw * 1000`).
- **Porcentaje de carga del generador:**
  $$\%\text{Carga} = \frac{\text{consumoTotalKw}}{\text{potenciaNominalKw}} \times 100$$
- **Consumo específico (`gal/kWh`) por interpolación lineal con clamp:**
  - Si `porcentajeCarga <= 50`: usar `consumo_gal_kwh_50`.
  - Si `50 < porcentajeCarga < 75`: interpolar linealmente entre `(50, c50)` y `(75, c75)`.
  - Si `75 <= porcentajeCarga < 100`: interpolar linealmente entre `(75, c75)` y `(100, c100)`.
  - Si `porcentajeCarga >= 100`: usar `consumo_gal_kwh_100` (y marcar advertencia de sobrecarga).
- **Consumo horario y autonomía:**
  - `consumoGalHora = consumoTotalKw * consumoEspecificoGalKwh`
  - `autonomiaHoras = (dieselActualGal <= 0) ? 0 : dieselActualGal / consumoGalHora`
- **Caso de prueba exacto del Apéndice A (`120 gal`, `Caterpillar C9 250 kW`, corte `12 h`):**
  1. Inicio (`P1+P2+P3+P4 = 180 kW`, `72 %` carga → `0.07272 gal/kWh`): `13.09 gal/h` → **`9.17 h`** (No alcanza).
  2. Apagar `P4` (`P1+P2+P3 = 160 kW`, `64 %` carga → `0.07464 gal/kWh`): `11.94 gal/h` → **`10.05 h`** (No alcanza).
  3. Apagar `P3` (`P1+P2 = 120 kW`, `48 %` carga → `0.0780 gal/kWh`): `9.36 gal/h` → **`12.82 h`** (Sí alcanza).
  4. Diésel consumido en 12 h: `112.32 gal` → **`7.68 gal` restantes** (`2.56 %` del tanque de 300 gal → activa alerta `< 20 %`).

### RF-08: Plan de apagado por prioridades
1. Calcular autonomía con todas las áreas activas; si `autonomia >= horasCorte` y sin sobrecarga → `SIN_APAGADO`.
2. Si no alcanza: apagar áreas `P4` (ordenadas por mayor consumo o secuencia) y recalcular.
3. Si aún no alcanza: apagar áreas `P3` y recalcular → si alcanza, estado `CON_DESLASTRE`.
4. Si aún no alcanza: proponer apagado de áreas `P2` en estado **`PENDIENTE_APROBACION_P2`** (`requiere_aprobacion = true`) hasta que el Jefe de Planta lo confirme explícitamente.
5. **NUNCA** apagar áreas `P1` o `es_cadena_frio = true`. Si con solo `P1` encendido tampoco alcanza para `horasCorte`, marcar estado **`ALERTA_ROJA`** y calcular `hora_agotamiento = inicioCorte + autonomiaEnMinutos`.

### RF-09 y RF-10: Hoja de ruta, Costos y Pedidos de diésel
- **RF-09:** `tarifa_kwh > 0` y `precio_galon > 0`. Calcular con `BigDecimal` (`scale = 2, HALF_UP`):
  - `costo_diesel = galonesConsumidos * precioGalon`
  - `costo_red = kWhEntregados * tarifaKwh`
  - `galones_ahorrados = (consumoGalHoraInicial - consumoGalHoraFinal) * horasCorte`
- **RF-10:** si `diesel_restante_gal < 0.20 * capacidad_tanque_gal`, activar alerta y permitir pedido con `0 < cantidad_gal <= (capacidad_tanque_gal - diesel_actual_gal)`. Si la pasarela rechaza el pago, lanzar excepción y revertir la transacción completa (`@Transactional`).

### RF-11 y RF-12: Seguridad y Auditoría / Historial
- **RF-11:** contraseñas con `BCryptPasswordEncoder` (mínimo 8 caracteres al crear); timeout de sesión `15m`; bloqueo de `10 minutos` tras `5` intentos fallidos; registro en `registro_acceso` y bitácora `auditoria`; RBAC estricto `ADMIN` vs `JEFE_PLANTA`.
- **RF-12:** consulta paginada (`20` registros por página) filtrable por planta y rango de fechas (`fechaInicio <= fechaFin`).

---

## 3. Contratos JSON de Simuladores Externos

### A. Telemetría IoT (`POST /api/v1/telemetria`)
Header obligatorio: `X-API-KEY: <hydrovolt.iot.api-key>`
```json
{
  "plantaId": 1,
  "fechaHora": "2026-12-07T14:30:00",
  "galonesTanque": 120.00,
  "origen": "JSON",
  "areas": [
    { "areaId": 1, "consumoKw": 25.00, "factorPotencia": 0.95 },
    { "areaId": 2, "consumoKw": 30.00, "factorPotencia": 0.94 }
  ]
}
```

### B. Pasarela de Pagos Simulada (`POST http://localhost:8081/api/v1/pagos/autorizar`)
Request:
```json
{
  "ruc": "1799999999001",
  "montoUsd": 324.00,
  "galones": 180.00,
  "numeroTarjeta": "4111111111111234",
  "referencia": "PLAN-15"
}
```
Response:
```json
{
  "aprobado": true,
  "estado": "APROBADO",
  "codigoAutorizacion": "AUTH-20261207-984210",
  "mensaje": "Transaccion de prueba aprobada"
}
```
*(Regla del mock: cualquier tarjeta terminada en `0000` responde `aprobado: false`, `estado: "RECHAZADO"`, `codigoAutorizacion: null`.)*
