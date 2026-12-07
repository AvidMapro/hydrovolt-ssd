package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.telemetria.MonitorPlantaDto;
import ec.edu.uce.hydrovolt.dto.telemetria.TelemetriaPayloadRequest;
import ec.edu.uce.hydrovolt.model.AnomaliaLectura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface TelemetriaService {

    void procesarTelemetriaJson(TelemetriaPayloadRequest payload);

    int procesarTelemetriaCsv(Integer plantaId, MultipartFile archivoCsv);

    MonitorPlantaDto obtenerMonitorActual(Integer plantaId);

    Page<AnomaliaLectura> listarAnomalias(Pageable pageable);
}
