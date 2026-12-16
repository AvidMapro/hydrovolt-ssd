
package ec.edu.uce.hydrovolt.config;

import ec.edu.uce.hydrovolt.service.RegistroAccesoService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthFailureHandler
        extends SimpleUrlAuthenticationFailureHandler {

    private final RegistroAccesoService registroAccesoService;

    public CustomAuthFailureHandler(
            RegistroAccesoService registroAccesoService) {

        this.registroAccesoService = registroAccesoService;

        setDefaultFailureUrl("/login?error");
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException, ServletException {

        String username = request.getParameter("username");

        if (username != null) {
            username = username.trim();
        }

        registroAccesoService.registrarFallido(username);

        super.onAuthenticationFailure(
                request, response, exception);
    }
}
