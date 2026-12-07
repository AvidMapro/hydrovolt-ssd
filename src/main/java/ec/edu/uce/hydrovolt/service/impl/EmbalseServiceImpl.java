package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.repository.CurvaAlturaVolumenRepository;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.service.EmbalseService;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

@Service
public class EmbalseServiceImpl implements EmbalseService {

    private static final String TODO_MSG = "TODO Sprint 1";

    private final EmbalseRepository embalseRepository;
    private final CurvaAlturaVolumenRepository curvaRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;
    private final OpenMeteoClient openMeteoClient;
    private final SemaforoService semaforoService;

    public EmbalseServiceImpl(
            EmbalseRepository embalseRepository,
            CurvaAlturaVolumenRepository curvaRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository,
            OpenMeteoClient openMeteoClient,
            SemaforoService semaforoService) {
        this.embalseRepository = embalseRepository;
        this.curvaRepository = curvaRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
        this.openMeteoClient = openMeteoClient;
        this.semaforoService = semaforoService;
    }

    @Override
    public List<Embalse> listarEmbalses() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public BigDecimal calcularAguaUtil(Integer embalseId, BigDecimal cotaMsnm) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public SemaforoResumenDto registrarLectura(LecturaEmbalseRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<SemaforoResumenDto> importarCsv(Integer embalseId, MultipartFile archivoCsv) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Page<LecturaEmbalse> listarLecturas(Integer embalseId, Pageable pageable) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
