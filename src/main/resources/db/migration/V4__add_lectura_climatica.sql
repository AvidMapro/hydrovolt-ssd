
-- ============================================================================
-- HydroVolt-SSD - V4__add_lectura_climatica.sql
-- Historial de pronosticos climaticos y respaldo de Open-Meteo (S2-01)
-- Compatible con PostgreSQL 16 y H2 en modo PostgreSQL
-- ============================================================================

CREATE TABLE lectura_climatica (
    id_lectura_climatica BIGSERIAL PRIMARY KEY,

    id_embalse INT NOT NULL REFERENCES embalse(id_embalse),

    fecha_hora TIMESTAMP NOT NULL,

    lluvia_7d_mm NUMERIC(7, 2) NOT NULL,

    estimada BOOLEAN NOT NULL DEFAULT FALSE,

    origen VARCHAR(25) NOT NULL,

    CONSTRAINT chk_clima_lluvia
        CHECK (lluvia_7d_mm >= 0),

    CONSTRAINT chk_clima_origen
        CHECK (origen IN (
            'OPEN_METEO',
            'RESPALDO_HISTORICO',
            'SIN_HISTORIAL'
        )),

    CONSTRAINT chk_clima_origen_estimada
        CHECK (
            (origen = 'OPEN_METEO' AND estimada = FALSE)
            OR
            (origen = 'RESPALDO_HISTORICO' AND estimada = TRUE)
            OR
            (origen = 'SIN_HISTORIAL' AND estimada = TRUE)
        ),

    CONSTRAINT chk_clima_sin_historial
        CHECK (
            origen <> 'SIN_HISTORIAL'
            OR lluvia_7d_mm = 0
        )
);

-- Indice para consultar el historial climatico de cada embalse.
CREATE INDEX idx_clima_embalse_fecha
    ON lectura_climatica (
        id_embalse,
        fecha_hora DESC
    );

-- Indice para recuperar los ultimos pronosticos exitosos.
CREATE INDEX idx_clima_embalse_origen_fecha
    ON lectura_climatica (
        id_embalse,
        origen,
        fecha_hora DESC
    );
