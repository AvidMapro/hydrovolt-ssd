package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.telemetria.MonitorPlantaDto;
import ec.edu.uce.hydrovolt.dto.telemetria.TelemetriaPayloadRequest;
import ec.edu.uce.hydrovolt.service.TelemetriaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/telemetria")
public class TelemetriaRestController {

    private final TelemetriaService telemetriaService;

    public TelemetriaRestController(TelemetriaService telemetriaService) {
        this.telemetriaService = telemetriaService;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> recibirLectura(@Valid @RequestBody TelemetriaPayloadRequest payload) {
        telemetriaService.procesarTelemetriaJson(payload);
        return ResponseEntity.accepted().body(Map.of("estado", "RECIBIDO"));
    }

    @GetMapping("/planta/{plantaId}/actual")
    public ResponseEntity<MonitorPlantaDto> obtenerActual(@PathVariable Integer plantaId) {
        return ResponseEntity.ok(telemetriaService.obtenerMonitorActual(plantaId));
    }
}
