# Sprint 2 - Integracion climatica y semaforo

Responsable: Michael Lanchimba (Andres)
Rama: feat/andres-clima-semaforo
Tareas: S2-01 y S2-04
Modulo: Embalses y Semaforo

## 1. S2-01 - Integracion con Open-Meteo

Se implemento la consulta del pronostico de precipitacion
acumulada para los proximos siete dias de Mazar y Amaluza.

- Cliente HTTP mediante Spring RestClient.
- Tiempo limite de consulta configurado en 3000 ms.
- Coordenadas obtenidas desde la entidad Embalse.
- Validacion de la respuesta y acumulacion con BigDecimal.
- Almacenamiento del resultado en PostgreSQL.

Si la API falla, se calcula el promedio de hasta las ultimas
cinco consultas exitosas del mismo embalse.

Los resultados se identifican mediante tres origenes:

- OPEN_METEO: pronostico obtenido directamente de la API.
- RESPALDO_HISTORICO: promedio de consultas anteriores.
- SIN_HISTORIAL: no existe informacion disponible.

El valor cero utilizado cuando no existe historial es un
valor tecnico y no representa ausencia real de lluvia.

Archivos principales:

- OpenMeteoClientImpl.java
- OpenMeteoResponse.java
- EjecutorConsultaClimatica.java
- LecturaClimatica.java
- LecturaClimaticaRepository.java

## 2. S2-04 - Motor del semaforo

El motor combina los dias de reserva hidraulica con el
pronostico de precipitacion acumulada.

Clasificacion hidraulica inicial:

| Color | Dias de reserva | Horas referenciales |
|---|---|---|
| VERDE | Desde 25.01 | 0 |
| AMARILLO | 15.00 a 25.00 | 3 a 4 |
| NARANJA | 8.00 a 14.99 | 6 a 8 |
| ROJO | 0.00 a 7.99 | 10 a 14 |

Configuracion climatica inicial:

- Lluvia baja: menor a 10 mm.
- Lluvia media: desde 10 hasta menos de 30 mm.
- Lluvia alta: desde 30 mm.
- Vigencia hidraulica: 2 dias.
- Vigencia climatica: 24 horas.

Si la precipitacion es baja y los datos estan vigentes,
el riesgo aumenta un nivel, sin superar ROJO.

La precipitacion media o alta no reduce el riesgo
hidraulico automaticamente.

Cuando los datos hidraulicos estan desactualizados,
el color se presenta como referencial y no se muestran
horas de corte como estimacion vigente.

Si no existe informacion climatica vigente, se utiliza
unicamente el criterio hidraulico.

Los umbrales son configurables y corresponden a un modelo
academico, no a una prediccion oficial de racionamiento.

Archivos principales:

- SemaforoServiceImpl.java
- MotorSemaforo.java
- ClasificadorPrecipitacion.java
- ValidadorVigencia.java
- ConfiguracionClimaticaServiceImpl.java
- SemaforoAdministracionService.java

## 3. Cambios en la base de datos

Se agregaron tres migraciones Flyway:

| Migracion | Cambio |
|---|---|
| V4__add_lectura_climatica.sql | Crea la tabla lectura_climatica, restricciones e indices. |
| V5__add_configuracion_climatica_semaforo.sql | Crea la tabla de configuracion climatica e inserta valores iniciales. |
| V6__add_fecha_origen_climatica.sql | Agrega la fecha de origen mas antigua del pronostico. |

Justificacion:

V4 permite almacenar pronosticos independientemente de las
lecturas hidraulicas, evitando modificar su historial.

V5 permite administrar los umbrales y vigencias sin modificar
el codigo fuente.

V6 permite determinar la antiguedad real del respaldo
historico, evitando considerar vigente una estimacion
generada a partir de informacion antigua.

Los respaldos anteriores sin fecha de origen conservan
el valor NULL y no se consideran informacion vigente.

No se modificaron las migraciones V1, V2 ni V3.

Las migraciones V4, V5 y V6 fueron aplicadas y verificadas
en PostgreSQL local mediante Flyway.

## 4. Interfaz web y seguridad

Rutas principales:

- /planta/semaforo
  Consulta del estado de los embalses y reglas de riesgo.

- /admin/semaforo
  Actualizacion manual del pronostico, configuracion
  climatica y administracion de reglas.

Se reutiliza el layout existente del proyecto.

La administracion permite modificar los limites de cada
regla y ajusta los limites vecinos para evitar vacios
o superposiciones entre rangos.

Las operaciones administrativas se protegen mediante
los roles existentes y CSRF.

Se registra en auditoria:

- Actualizacion del pronostico.
- Modificacion de reglas del semaforo.
- Modificacion de la configuracion climatica.
- Usuario responsable y detalle de la operacion.

## 5. Validacion realizada

Se implementaron pruebas para:

- Consulta exitosa de Open-Meteo.
- Fallos de conexion y timeout.
- Respaldo historico y ausencia de historial.
- Persistencia y trazabilidad climatica.
- Clasificacion y limites del semaforo.
- Vigencia de los datos.
- Administracion de reglas.
- Seguridad y permisos de acceso.

La validacion general con Maven y JaCoCo fue exitosa.

Cobertura general del proyecto:

- Instrucciones: 92.80 %.
- Lineas: 93.13 %.
- Ramas: 88.29 %.

Se verificaron manualmente las interfaces, la consulta
real a Open-Meteo y los registros de auditoria.

No se incluyen capturas de pantalla. Los resultados
pueden reproducirse mediante las pruebas y la aplicacion.

## 6. Instrucciones para integracion

Requisitos: Java 21, Maven y PostgreSQL 16.

Levantar PostgreSQL:

    docker compose up -d postgres

Ejecutar validacion general:

    mvn clean verify

Consultar el reporte de cobertura:

    target/site/jacoco/index.html

Iniciar la aplicacion:

    mvn spring-boot:run

Flyway aplicara las migraciones pendientes al iniciar
la aplicacion con la configuracion habitual del proyecto.

Verificar las rutas /planta/semaforo y /admin/semaforo
con los usuarios correspondientes.

Antes de integrar, comprobar que las versiones V4, V5 y V6
no coincidan con nuevas migraciones de otras ramas.

La validacion definitiva de SonarQube Cloud queda pendiente
de la integracion y ejecucion del flujo de calidad del equipo.

No se modificaron los modulos de catalogo, telemetria,
autonomia, deslastre, pedidos ni el layout compartido.