-- ============================================================================
-- HydroVolt-SSD - V1__init_schema.sql
-- Esquema relacional completo (17 tablas) compatible con PostgreSQL 16
-- ============================================================================

CREATE TABLE embalse (
    id_embalse SERIAL PRIMARY KEY,
    nombre VARCHAR(60) NOT NULL UNIQUE,
    latitud NUMERIC(8, 5) NOT NULL,
    longitud NUMERIC(8, 5) NOT NULL,
    cota_minima_msnm NUMERIC(7, 2) NOT NULL,
    cota_maxima_msnm NUMERIC(7, 2) NOT NULL,
    CONSTRAINT chk_embalse_cota_rango CHECK (cota_maxima_msnm > cota_minima_msnm)
);

CREATE TABLE curva_altura_volumen (
    id_curva SERIAL PRIMARY KEY,
    id_embalse INT NOT NULL REFERENCES embalse(id_embalse) ON DELETE CASCADE,
    cota_msnm NUMERIC(7, 2) NOT NULL,
    volumen_hm3 NUMERIC(10, 3) NOT NULL CHECK (volumen_hm3 >= 0),
    CONSTRAINT uk_curva_embalse_cota UNIQUE (id_embalse, cota_msnm)
);

CREATE TABLE regla_semaforo (
    id_regla SERIAL PRIMARY KEY,
    color VARCHAR(15) NOT NULL UNIQUE CHECK (color IN ('VERDE', 'AMARILLO', 'NARANJA', 'ROJO')),
    dias_min NUMERIC(5, 2) NOT NULL CHECK (dias_min >= 0),
    dias_max NUMERIC(5, 2),
    horas_corte_min INT NOT NULL CHECK (horas_corte_min >= 0),
    horas_corte_max INT NOT NULL,
    CONSTRAINT chk_regla_horas_rango CHECK (horas_corte_max >= horas_corte_min)
);

CREATE TABLE lectura_embalse (
    id_lectura BIGSERIAL PRIMARY KEY,
    id_embalse INT NOT NULL REFERENCES embalse(id_embalse),
    id_regla INT NOT NULL REFERENCES regla_semaforo(id_regla),
    fecha DATE NOT NULL,
    cota_msnm NUMERIC(7, 2) NOT NULL,
    caudal_entrada_m3s NUMERIC(8, 2) NOT NULL CHECK (caudal_entrada_m3s >= 0),
    caudal_salida_m3s NUMERIC(8, 2) NOT NULL CHECK (caudal_salida_m3s >= 0),
    agua_util_hm3 NUMERIC(10, 3) NOT NULL CHECK (agua_util_hm3 >= 0),
    perdida_diaria_hm3 NUMERIC(8, 4) NOT NULL,
    dias_reserva NUMERIC(6, 2) NOT NULL CHECK (dias_reserva >= 0),
    lluvia_7d_mm NUMERIC(7, 2) NOT NULL DEFAULT 0 CHECK (lluvia_7d_mm >= 0),
    lluvia_estimada BOOLEAN NOT NULL DEFAULT FALSE,
    color_semaforo VARCHAR(15) NOT NULL CHECK (color_semaforo IN ('VERDE', 'AMARILLO', 'NARANJA', 'ROJO')),
    CONSTRAINT uk_lectura_embalse_fecha UNIQUE (id_embalse, fecha)
);

CREATE TABLE generador (
    id_generador SERIAL PRIMARY KEY,
    marca VARCHAR(40) NOT NULL,
    modelo VARCHAR(60) NOT NULL,
    potencia_kw NUMERIC(8, 2) NOT NULL CHECK (potencia_kw > 0),
    consumo_gal_kwh_50 NUMERIC(5, 4) NOT NULL CHECK (consumo_gal_kwh_50 BETWEEN 0.0300 AND 0.1500),
    consumo_gal_kwh_75 NUMERIC(5, 4) NOT NULL CHECK (consumo_gal_kwh_75 BETWEEN 0.0300 AND 0.1500),
    consumo_gal_kwh_100 NUMERIC(5, 4) NOT NULL CHECK (consumo_gal_kwh_100 BETWEEN 0.0300 AND 0.1500),
    CONSTRAINT uk_generador_marca_modelo UNIQUE (marca, modelo)
);

CREATE TABLE ups (
    id_ups SERIAL PRIMARY KEY,
    marca VARCHAR(40) NOT NULL,
    modelo VARCHAR(60) NOT NULL,
    capacidad_wh NUMERIC(10, 2) NOT NULL CHECK (capacidad_wh > 0),
    eficiencia NUMERIC(3, 2) NOT NULL CHECK (eficiencia BETWEEN 0.50 AND 0.99),
    CONSTRAINT uk_ups_marca_modelo UNIQUE (marca, modelo)
);

CREATE TABLE planta (
    id_planta SERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    ruc VARCHAR(13) NOT NULL UNIQUE,
    capacidad_tanque_gal NUMERIC(10, 2) NOT NULL CHECK (capacidad_tanque_gal > 0),
    diesel_actual_gal NUMERIC(10, 2) NOT NULL CHECK (diesel_actual_gal >= 0),
    id_generador INT NOT NULL REFERENCES generador(id_generador) ON DELETE RESTRICT,
    id_ups INT REFERENCES ups(id_ups) ON DELETE RESTRICT,
    CONSTRAINT chk_planta_diesel_capacidad CHECK (diesel_actual_gal <= capacidad_tanque_gal)
);

CREATE TABLE area (
    id_area SERIAL PRIMARY KEY,
    id_planta INT NOT NULL REFERENCES planta(id_planta) ON DELETE CASCADE,
    nombre VARCHAR(100) NOT NULL,
    consumo_kw NUMERIC(8, 2) NOT NULL CHECK (consumo_kw >= 0),
    prioridad VARCHAR(2) NOT NULL CHECK (prioridad IN ('P1', 'P2', 'P3', 'P4')),
    es_cadena_frio BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_area_cadena_frio_p1 CHECK (NOT (es_cadena_frio = TRUE AND prioridad <> 'P1')),
    CONSTRAINT uk_area_planta_nombre UNIQUE (id_planta, nombre)
);

CREATE TABLE lectura_consumo (
    id_lectura_consumo BIGSERIAL PRIMARY KEY,
    id_planta INT NOT NULL REFERENCES planta(id_planta),
    fecha_hora TIMESTAMP NOT NULL,
    galones_tanque NUMERIC(10, 2) NOT NULL CHECK (galones_tanque >= 0),
    CONSTRAINT uk_lectura_consumo_planta_fecha UNIQUE (id_planta, fecha_hora)
);

CREATE TABLE lectura_consumo_area (
    id_detalle BIGSERIAL PRIMARY KEY,
    id_lectura_consumo BIGINT NOT NULL REFERENCES lectura_consumo(id_lectura_consumo) ON DELETE CASCADE,
    id_area INT NOT NULL REFERENCES area(id_area),
    consumo_kw NUMERIC(8, 2) NOT NULL CHECK (consumo_kw >= 0),
    factor_potencia NUMERIC(3, 2) CHECK (factor_potencia IS NULL OR (factor_potencia > 0 AND factor_potencia <= 1.00)),
    CONSTRAINT uk_lectura_detalle_area UNIQUE (id_lectura_consumo, id_area)
);

CREATE TABLE anomalia_lectura (
    id_anomalia BIGSERIAL PRIMARY KEY,
    id_planta INT REFERENCES planta(id_planta),
    fecha_hora TIMESTAMP NOT NULL,
    origen VARCHAR(20) NOT NULL,
    motivo VARCHAR(200) NOT NULL,
    contenido_recibido TEXT
);

CREATE TABLE usuario (
    id_usuario SERIAL PRIMARY KEY,
    id_planta INT REFERENCES planta(id_planta),
    username VARCHAR(40) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('ADMIN', 'JEFE_PLANTA')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    intentos_fallidos INT NOT NULL DEFAULT 0 CHECK (intentos_fallidos >= 0),
    bloqueado_hasta TIMESTAMP
);

CREATE TABLE registro_acceso (
    id_acceso BIGSERIAL PRIMARY KEY,
    id_usuario INT REFERENCES usuario(id_usuario),
    username_intentado VARCHAR(40) NOT NULL,
    fecha_hora TIMESTAMP NOT NULL,
    resultado VARCHAR(20) NOT NULL CHECK (resultado IN ('EXITOSO', 'FALLIDO', 'BLOQUEADO'))
);

CREATE TABLE auditoria (
    id_auditoria BIGSERIAL PRIMARY KEY,
    id_usuario INT NOT NULL REFERENCES usuario(id_usuario),
    fecha_hora TIMESTAMP NOT NULL,
    accion VARCHAR(20) NOT NULL,
    entidad VARCHAR(40) NOT NULL,
    id_registro BIGINT NOT NULL,
    detalle TEXT
);

CREATE TABLE plan_apagado (
    id_plan BIGSERIAL PRIMARY KEY,
    id_planta INT NOT NULL REFERENCES planta(id_planta),
    id_usuario INT NOT NULL REFERENCES usuario(id_usuario),
    fecha_hora TIMESTAMP NOT NULL,
    inicio_corte TIMESTAMP NOT NULL,
    horas_corte INT NOT NULL CHECK (horas_corte BETWEEN 1 AND 24),
    consumo_total_kw NUMERIC(8, 2) NOT NULL CHECK (consumo_total_kw >= 0),
    autonomia_inicial_h NUMERIC(8, 2) NOT NULL CHECK (autonomia_inicial_h >= 0),
    autonomia_final_h NUMERIC(8, 2) NOT NULL CHECK (autonomia_final_h >= 0),
    autonomia_bateria_min NUMERIC(8, 1),
    estado VARCHAR(30) NOT NULL CHECK (estado IN ('SIN_APAGADO', 'CON_DESLASTRE', 'PENDIENTE_APROBACION_P2', 'ALERTA_ROJA')),
    hora_agotamiento TIMESTAMP,
    tarifa_kwh NUMERIC(8, 4) NOT NULL CHECK (tarifa_kwh > 0),
    precio_galon NUMERIC(8, 2) NOT NULL CHECK (precio_galon > 0),
    costo_diesel NUMERIC(10, 2),
    costo_red NUMERIC(10, 2),
    galones_ahorrados NUMERIC(10, 2),
    diesel_restante_gal NUMERIC(10, 2) NOT NULL
);

CREATE TABLE plan_area (
    id_plan_area BIGSERIAL PRIMARY KEY,
    id_plan BIGINT NOT NULL REFERENCES plan_apagado(id_plan) ON DELETE CASCADE,
    id_area INT NOT NULL REFERENCES area(id_area),
    prioridad_al_simular VARCHAR(2) NOT NULL CHECK (prioridad_al_simular IN ('P1', 'P2', 'P3', 'P4')),
    consumo_kw_al_simular NUMERIC(8, 2) NOT NULL CHECK (consumo_kw_al_simular >= 0),
    apagada BOOLEAN NOT NULL DEFAULT FALSE,
    orden_apagado INT,
    requiere_aprobacion BOOLEAN NOT NULL DEFAULT FALSE,
    aprobada BOOLEAN,
    CONSTRAINT chk_plan_area_p1_no_apagada CHECK (NOT (prioridad_al_simular = 'P1' AND apagada = TRUE)),
    CONSTRAINT uk_plan_area UNIQUE (id_plan, id_area)
);

CREATE TABLE orden_diesel (
    id_orden BIGSERIAL PRIMARY KEY,
    id_plan BIGINT NOT NULL REFERENCES plan_apagado(id_plan),
    cantidad_gal NUMERIC(10, 2) NOT NULL CHECK (cantidad_gal > 0),
    valor_usd NUMERIC(10, 2) NOT NULL CHECK (valor_usd > 0),
    estado_pago VARCHAR(20) NOT NULL CHECK (estado_pago IN ('PENDIENTE', 'APROBADO', 'RECHAZADO')),
    codigo_autorizacion VARCHAR(40),
    fecha_hora TIMESTAMP NOT NULL
);

-- Índices de rendimiento (RNF-01)
CREATE INDEX idx_lectura_consumo_planta_fecha ON lectura_consumo (id_planta, fecha_hora DESC);
CREATE INDEX idx_lectura_embalse_embalse_fecha ON lectura_embalse (id_embalse, fecha DESC);
CREATE INDEX idx_plan_apagado_planta_fecha ON plan_apagado (id_planta, fecha_hora DESC);
CREATE INDEX idx_auditoria_fecha ON auditoria (fecha_hora DESC);
CREATE INDEX idx_registro_acceso_fecha ON registro_acceso (fecha_hora DESC);
