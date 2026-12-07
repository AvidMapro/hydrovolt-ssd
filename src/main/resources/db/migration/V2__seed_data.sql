-- ============================================================================
-- HydroVolt-SSD - V2__seed_data.sql
-- Datos semilla oficiales: Embalses, Curvas, Semáforo, Catálogo,
-- Planta Agroindustrial Lácteos del Pichincha S.A. (9 áreas = 180 kW) y Usuarios
-- ============================================================================

-- 1. Embalses del complejo Paute (CELEC EP)
INSERT INTO embalse (nombre, latitud, longitud, cota_minima_msnm, cota_maxima_msnm) VALUES
    ('Mazar', -2.59640, -78.62470, 2115.00, 2153.00),
    ('Amaluza', -2.57360, -78.59190, 1978.00, 1991.00);

-- 2. Curvas altura-volumen referenciales
-- Mazar: 2115.00 - 2153.00 m s.n.m. (0 - 310 hm3 útiles)
INSERT INTO curva_altura_volumen (id_embalse, cota_msnm, volumen_hm3) VALUES
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2115.00, 0.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2120.00, 28.500),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2125.00, 62.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2130.00, 101.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2135.00, 144.500),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2140.00, 191.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2145.00, 238.500),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2150.00, 284.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Mazar'), 2153.00, 310.000);

-- Amaluza: 1978.00 - 1991.00 m s.n.m. (0 - 100 hm3 útiles)
INSERT INTO curva_altura_volumen (id_embalse, cota_msnm, volumen_hm3) VALUES
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1978.00, 0.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1981.00, 18.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1984.00, 39.500),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1987.00, 64.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1989.00, 82.000),
    ((SELECT id_embalse FROM embalse WHERE nombre = 'Amaluza'), 1991.00, 100.000);

-- 3. Reglas iniciales del semáforo de racionamiento (RF-03)
INSERT INTO regla_semaforo (color, dias_min, dias_max, horas_corte_min, horas_corte_max) VALUES
    ('VERDE', 25.01, NULL, 0, 0),
    ('AMARILLO', 15.00, 25.00, 3, 4),
    ('NARANJA', 8.00, 14.99, 6, 8),
    ('ROJO', 0.00, 7.99, 10, 14);

-- 4. Catálogo de generadores diésel (RF-04)
INSERT INTO generador (marca, modelo, potencia_kw, consumo_gal_kwh_50, consumo_gal_kwh_75, consumo_gal_kwh_100) VALUES
    ('Caterpillar', 'C9', 250.00, 0.0780, 0.0720, 0.0700),
    ('Cummins', 'C150D6', 150.00, 0.0820, 0.0760, 0.0730),
    ('Perkins', '2206C-E13TAG3', 350.00, 0.0750, 0.0700, 0.0680);

-- 5. Catálogo de baterías UPS (RF-04)
INSERT INTO ups (marca, modelo, capacidad_wh, eficiencia) VALUES
    ('APC', 'Smart-UPS SRT', 10000.00, 0.92),
    ('Eaton', '9PX 6000i', 6000.00, 0.94);

-- 6. Planta ficticia obligatoria (Apéndice B)
INSERT INTO planta (nombre, ruc, capacidad_tanque_gal, diesel_actual_gal, id_generador, id_ups) VALUES
    (
        'Planta Agroindustrial Lácteos del Pichincha S.A.',
        '1799999999001',
        300.00,
        120.00,
        (SELECT id_generador FROM generador WHERE marca = 'Caterpillar' AND modelo = 'C9'),
        (SELECT id_ups FROM ups WHERE marca = 'APC' AND modelo = 'Smart-UPS SRT')
    );

-- 7. Las 9 áreas exactas del escenario simulado (Total = 180.00 kW)
-- P1 = 70.00 kW | P2 = 50.00 kW | P3 = 40.00 kW | P4 = 20.00 kW
INSERT INTO area (id_planta, nombre, consumo_kw, prioridad, es_cadena_frio) VALUES
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Tanques de enfriamiento de leche cruda', 25.00, 'P1', TRUE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Cuartos fríos de leche y yogur', 30.00, 'P1', TRUE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Cámaras de frío y maduración de quesos y mantequilla', 15.00, 'P1', TRUE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Línea de pasteurización y homogeneización', 35.00, 'P2', FALSE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Envasado en marcha y laboratorio de control de calidad', 15.00, 'P2', FALSE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Sistema CIP de lavado de equipos', 20.00, 'P3', FALSE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Bombas auxiliares, compresores de aire y bodega de empaques', 20.00, 'P3', FALSE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Oficinas administrativas y comedor', 12.00, 'P4', FALSE),
    ((SELECT id_planta FROM planta WHERE ruc = '1799999999001'), 'Iluminación exterior, parqueaderos y climatización administrativa', 8.00, 'P4', FALSE);

-- 8. Usuarios iniciales con hashes BCrypt reales
-- admin / Admin2026! | jefe.planta / Planta2026!
INSERT INTO usuario (id_planta, username, password_hash, rol, activo, intentos_fallidos) VALUES
    (
        NULL,
        'admin',
        '$2a$10$owfydgco2ugUyHxbZWdHD.BqCaZBp30LYaNQTkmmIRzKbtX3GL0v6',
        'ADMIN',
        TRUE,
        0
    ),
    (
        (SELECT id_planta FROM planta WHERE ruc = '1799999999001'),
        'jefe.planta',
        '$2a$10$afoW2ifj6iz9Y.aI7LzcA.mJfItvRh06NUsareSQlw0FFSK2ezxfu',
        'JEFE_PLANTA',
        TRUE,
        0
    );
