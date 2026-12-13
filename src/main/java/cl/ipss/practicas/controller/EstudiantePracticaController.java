package cl.ipss.practicas.controller;

import java.security.Principal;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.ipss.practicas.dto.PracticaForm;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.Estudiante;
import cl.ipss.practicas.service.PersonaService;
import cl.ipss.practicas.service.PracticaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Perfil ESTUDIANTE: agregar y leer sus propias prácticas.
 * Todas las rutas /estudiante/** exigen el rol ESTUDIANTE (ver SeguridadConfig).
 */
@Controller
@RequestMapping("/estudiante/practicas")
@RequiredArgsConstructor
public class EstudiantePracticaController {

    private final PracticaService practicaService;
    private final PersonaService personaService;

    /**
     * El estudiante NO puede elegir a qué estudiante pertenece la práctica: siempre es él mismo.
     * Se bloquea el campo estudianteId para que no se pueda enviar manipulando el formulario.
     */
    @InitBinder("practicaForm")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setDisallowedFields("estudianteId");
    }

    /** LEER: lista de las prácticas del estudiante que inició sesión. */
    @GetMapping
    public String listar(Principal principal, Model model) {
        Estudiante estudiante = personaService.estudianteActual(principal.getName());
        model.addAttribute("estudiante", estudiante);
        model.addAttribute("practicas", practicaService.listarDeEstudiante(estudiante.getId()));
        return "estudiante/lista";
    }

    /** LEER: detalle de una práctica propia (si es de otro estudiante responde 404). */
    @GetMapping("/{id}")
    public String detalle(@PathVariable("id") Long id, Principal principal, Model model) {
        Estudiante estudiante = personaService.estudianteActual(principal.getName());
        model.addAttribute("practica", practicaService.obtenerDeEstudiante(id, estudiante.getId()));
        model.addAttribute("urlVolver", "/estudiante/practicas");
        return "practicas/detalle";
    }

    /** AGREGAR: formulario vacío. */
    @GetMapping("/nueva")
    public String nueva(Principal principal, Model model) {
        model.addAttribute("practicaForm", new PracticaForm());
        prepararFormulario(personaService.estudianteActual(principal.getName()), model);
        return "practicas/formulario";
    }

    /** AGREGAR: guarda la práctica a nombre del estudiante que inició sesión. */
    @PostMapping
    public String crear(@Valid @ModelAttribute("practicaForm") PracticaForm form, BindingResult errores,
            Principal principal, Model model, RedirectAttributes redirect) {
        Estudiante estudiante = personaService.estudianteActual(principal.getName());
        if (!errores.hasErrors()) {
            try {
                practicaService.crearDeEstudiante(form, estudiante.getId());
                redirect.addFlashAttribute("mensaje", "Práctica registrada correctamente.");
                return "redirect:/estudiante/practicas";
            } catch (ReglaNegocioException e) {
                errores.rejectValue(e.getCampo(), "regla", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.reject("integridad", "No se pudo guardar la práctica. Revisa los datos de empresa y jefe directo antes de reintentar.");
            }
        }
        prepararFormulario(estudiante, model);
        return "practicas/formulario";
    }

    private void prepararFormulario(Estudiante estudiante, Model model) {
        model.addAttribute("estudiante", estudiante);
        model.addAttribute("titulo", "Registrar mi práctica");
        model.addAttribute("accion", "/estudiante/practicas");
        model.addAttribute("urlVolver", "/estudiante/practicas");
        model.addAttribute("esProfesor", false);
        model.addAttribute("profesores", personaService.listarProfesores());
    }
}
