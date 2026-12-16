
package ec.edu.uce.hydrovolt.config;

import ec.edu.uce.hydrovolt.service.RegistroAccesoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthSuccessHandler
        extends SimpleUrlAuthenticationSuccessHandler {

    private final RegistroAccesoService registroAccesoService;

    public CustomAuthSuccessHandler(
            RegistroAccesoService registroAccesoService) {

        this.registroAccesoService = registroAccesoService;

        setDefaultTargetUrl("/dashboard");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication)
            throws IOException, ServletException {

        registroAccesoService.registrarExitoso(
                authentication.getName());

        super.onAuthenticationSuccess(
                request, response, authentication);
    }
}
