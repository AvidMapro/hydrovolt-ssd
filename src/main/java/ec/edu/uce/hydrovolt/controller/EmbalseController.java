package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.service.EmbalseService;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping({"/embalses", "/admin/embalses"})
public class EmbalseController {

    private static final String REDIRECT_EMBALSES = "redirect:/embalses";
    private static final String ATTR_EXITO = "mensajeExito";
    private static final String ATTR_ERROR = "mensajeError";
    private static final int TAMANO_PAGINA = 20;

    private final EmbalseService embalseService;

    public EmbalseController(EmbalseService embalseService) {
        this.embalseService = embalseService;
    }

    @GetMapping
    public String panelEmbalses(
            @RequestParam(required = false) Integer embalseId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        List<Embalse> embalses = embalseService.listarEmbalses();

        model.addAttribute("embalses", embalses);
        model.addAttribute("ultimasLecturas", obtenerUltimasLecturas(embalses));
        model.addAttribute("fechaActual", LocalDate.now());

        Integer seleccionado = seleccionarEmbalse(embalses, embalseId);

        Page<LecturaEmbalse> historial = Page.empty();

        if (seleccionado != null) {
            historial = embalseService.listarLecturas(
                    seleccionado,
                    PageRequest.of(Math.max(0, page), TAMANO_PAGINA));
        }

        model.addAttribute("embalseSeleccionado", seleccionado);
        model.addAttribute("historial", historial);

        return "embalses/index";
    }

    private Map<Integer, LecturaEmbalse> obtenerUltimasLecturas(
            List<Embalse> embalses) {

        Map<Integer, LecturaEmbalse> ultimas = new LinkedHashMap<>();

        for (Embalse embalse : embalses) {
            embalseService.listarLecturas(
                    embalse.getId(), PageRequest.of(0, 1))
                    .stream()
                    .findFirst()
                    .ifPresent(lectura ->
                            ultimas.put(embalse.getId(), lectura));
        }

        return ultimas;
    }

    private Integer seleccionarEmbalse(
            List<Embalse> embalses, Integer embalseId) {

        if (embalseId != null && embalses.stream()
                .anyMatch(embalse -> embalse.getId().equals(embalseId))) {
            return embalseId;
        }

        return embalses.isEmpty() ? null : embalses.getFirst().getId();
    }

    @PostMapping("/lecturas")
    public String registrarLectura(
            @Valid @ModelAttribute LecturaEmbalseRequest request,
            BindingResult resultado,
            RedirectAttributes redirectAttributes) {

        if (resultado.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    ATTR_ERROR,
                    "Revise la fecha, la cota y los caudales ingresados.");
        } else {
            SemaforoResumenDto lectura =
                    embalseService.registrarLectura(request);

            redirectAttributes.addFlashAttribute(
                    ATTR_EXITO,
                    "Lectura registrada correctamente para "
                            + lectura.nombreEmbalse());
        }

        if (request.embalseId() != null) {
            redirectAttributes.addAttribute(
                    "embalseId", request.embalseId());
        }

        return REDIRECT_EMBALSES;
    }

    @PostMapping("/{id}/importar-csv")
    public String importarCsv(
            @PathVariable Integer id,
            @RequestParam("archivo") MultipartFile archivo,
            RedirectAttributes redirectAttributes) {

        List<SemaforoResumenDto> lecturas =
                embalseService.importarCsv(id, archivo);

        redirectAttributes.addFlashAttribute(
                ATTR_EXITO,
                "Importacion completada: "
                        + lecturas.size() + " lecturas registradas.");

        redirectAttributes.addAttribute("embalseId", id);

        return REDIRECT_EMBALSES;
    }

    @ExceptionHandler({
            BusinessValidationException.class,
            ResourceNotFoundException.class,
            IllegalArgumentException.class
    })
    public String manejarError(
            RuntimeException exception,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                ATTR_ERROR, exception.getMessage());

        return REDIRECT_EMBALSES;
    }
}
