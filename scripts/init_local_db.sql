-- Script para inicializar la base de datos local de HydroVolt-SSD sin Docker
-- Ejecutar como superusuario postgres:
--   psql -U postgres -h localhost -p 5432 -f scripts/init_local_db.sql

CREATE USER hydrovolt WITH PASSWORD 'hydrovolt123';
CREATE DATABASE hydrovolt_db OWNER hydrovolt;
GRANT ALL PRIVILEGES ON DATABASE hydrovolt_db TO hydrovolt;
