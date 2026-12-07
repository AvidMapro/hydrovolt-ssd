package ec.edu.uce.hydrovolt.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildApiError(HttpStatus.NOT_FOUND, ex.getMessage());
        }
        model.addAttribute("statusCode", HttpStatus.NOT_FOUND.value());
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/403";
    }

    @ExceptionHandler(BusinessValidationException.class)
    public Object handleBusinessValidation(BusinessValidationException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildApiError(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        model.addAttribute("statusCode", HttpStatus.BAD_REQUEST.value());
        model.addAttribute("errorMessage", ex.getMessage());
        return "dashboard/index";
    }

    @ExceptionHandler(UnsupportedOperationException.class)
    public Object handleTodoSprint(UnsupportedOperationException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return buildApiError(HttpStatus.NOT_IMPLEMENTED, ex.getMessage());
        }
        model.addAttribute("statusCode", HttpStatus.NOT_IMPLEMENTED.value());
        model.addAttribute("errorMessage", ex.getMessage());
        return "dashboard/index";
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }

    private ResponseEntity<Map<String, Object>> buildApiError(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", status.value(),
                "error", status.getReasonPhrase(),
                "message", message != null ? message : "Error en la solicitud"
        ));
    }
}
