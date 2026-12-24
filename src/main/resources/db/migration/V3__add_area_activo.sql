-- ============================================================================
-- HydroVolt-SSD - V3__add_area_activo.sql
-- Agrega estado operativo (activo/inactivo) a la tabla area (RF-05 / S2-02)
-- ============================================================================

ALTER TABLE area
    ADD COLUMN activo BOOLEAN NOT NULL DEFAULT TRUE;
