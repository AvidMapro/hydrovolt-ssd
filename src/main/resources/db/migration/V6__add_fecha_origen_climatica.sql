-- Conserva la antiguedad real de los datos climaticos.
ALTER TABLE lectura_climatica
    ADD COLUMN fecha_origen_mas_antigua TIMESTAMP;

-- Los pronosticos directos utilizan su fecha de registro.
UPDATE lectura_climatica
SET fecha_origen_mas_antigua = fecha_hora
WHERE origen = 'OPEN_METEO';

-- La fecha de origen no puede ser posterior al registro.
ALTER TABLE lectura_climatica
    ADD CONSTRAINT chk_clima_fecha_origen
    CHECK (
        fecha_origen_mas_antigua IS NULL
        OR fecha_origen_mas_antigua <= fecha_hora
    );

-- Los registros sin historial no tienen fecha de origen.
ALTER TABLE lectura_climatica
    ADD CONSTRAINT chk_clima_fecha_sin_historial
    CHECK (
        origen <> 'SIN_HISTORIAL'
        OR fecha_origen_mas_antigua IS NULL
    );

-- Los respaldos anteriores conservan NULL cuando
-- no existe trazabilidad verificable de sus fuentes.