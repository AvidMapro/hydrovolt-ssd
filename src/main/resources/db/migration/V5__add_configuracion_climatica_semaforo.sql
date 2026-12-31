-- Configuracion climatica del semaforo nacional.
-- Valores iniciales experimentales del prototipo.

CREATE TABLE configuracion_climatica_semaforo (
    id_configuracion INTEGER PRIMARY KEY,

    lluvia_baja_umbral_mm NUMERIC(7, 2) NOT NULL,

    lluvia_alta_umbral_mm NUMERIC(7, 2) NOT NULL,

    vigencia_hidraulica_dias INTEGER NOT NULL,

    vigencia_climatica_horas INTEGER NOT NULL,

    CONSTRAINT chk_config_clima_id
        CHECK (id_configuracion = 1),

    CONSTRAINT chk_config_clima_lluvia_baja
        CHECK (lluvia_baja_umbral_mm >= 0),

    CONSTRAINT chk_config_clima_lluvia_alta
        CHECK (lluvia_alta_umbral_mm > lluvia_baja_umbral_mm),

    CONSTRAINT chk_config_clima_vigencia_hidraulica
        CHECK (vigencia_hidraulica_dias > 0),

    CONSTRAINT chk_config_clima_vigencia_climatica
        CHECK (vigencia_climatica_horas > 0)
);

INSERT INTO configuracion_climatica_semaforo (
    id_configuracion,
    lluvia_baja_umbral_mm,
    lluvia_alta_umbral_mm,
    vigencia_hidraulica_dias,
    vigencia_climatica_horas
) VALUES (
    1,
    10.00,
    30.00,
    2,
    24
);