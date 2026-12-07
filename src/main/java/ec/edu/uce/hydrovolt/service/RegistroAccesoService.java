package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.model.RegistroAcceso;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RegistroAccesoService {

    void registrarExitoso(String username);

    void registrarFallido(String username);

    Page<RegistroAcceso> listar(Pageable pageable);
}
