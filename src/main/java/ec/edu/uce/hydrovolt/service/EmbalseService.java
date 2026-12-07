package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface EmbalseService {

    List<Embalse> listarEmbalses();

    BigDecimal calcularAguaUtil(Integer embalseId, BigDecimal cotaMsnm);

    SemaforoResumenDto registrarLectura(LecturaEmbalseRequest request);

    List<SemaforoResumenDto> importarCsv(Integer embalseId, MultipartFile archivoCsv);

    Page<LecturaEmbalse> listarLecturas(Integer embalseId, Pageable pageable);
}
