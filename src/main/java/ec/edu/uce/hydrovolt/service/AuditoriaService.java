package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.model.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AuditoriaService {

    void registrar(Integer usuarioId, String accion, String entidad, Long idRegistro, String detalle);

    Page<Auditoria> listar(Pageable pageable);
}
