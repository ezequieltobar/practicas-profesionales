package cl.ipss.practicas.controller;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.ipss.practicas.dto.PracticaForm;
import cl.ipss.practicas.exception.ReglaNegocioException;
import cl.ipss.practicas.model.Practica;
import cl.ipss.practicas.service.AuditoriaService;
import cl.ipss.practicas.service.PersonaService;
import cl.ipss.practicas.service.PracticaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Perfil PROFESOR: CRUD completo de todas las prácticas, más el historial de auditoría.
 * Todas las rutas /profesor/** exigen el rol PROFESOR (ver SeguridadConfig).
 *
 * Los formularios HTML solo envían GET y POST, por eso actualizar y eliminar usan POST
 * (igual que en el proyecto de clases). Eliminar pide confirmación antes de borrar.
 */
@Controller
@RequestMapping("/profesor")
@RequiredArgsConstructor
public class ProfesorPracticaController {

    private final PracticaService practicaService;
    private final PersonaService personaService;
    private final AuditoriaService auditoriaService;

    /** LEER: todas las prácticas, con filtro opcional por estudiante y búsqueda por texto. */
    @GetMapping("/practicas")
    public String listar(@RequestParam(name = "estudianteId", required = false) Long estudianteId,
            @RequestParam(name = "q", required = false) String q, Model model) {
        model.addAttribute("practicas", practicaService.listar(estudianteId, q));
        model.addAttribute("estudiantes", personaService.listarEstudiantes());
        model.addAttribute("estudianteId", estudianteId);
        model.addAttribute("q", q == null ? "" : q);
        return "profesor/lista";
    }

    /** LEER: detalle de cualquier práctica. */
    @GetMapping("/practicas/{id}")
    public String detalle(@PathVariable("id") Long id, Model model) {
        model.addAttribute("practica", practicaService.obtener(id));
        model.addAttribute("urlVolver", "/profesor/practicas");
        return "practicas/detalle";
    }

    /** AGREGAR: formulario vacío (el profesor elige el estudiante). */
    @GetMapping("/practicas/nueva")
    public String nueva(Model model) {
        model.addAttribute("practicaForm", new PracticaForm());
        prepararFormulario(model, null);
        return "practicas/formulario";
    }

    /** AGREGAR: registra una práctica en nombre del estudiante seleccionado. */
    @PostMapping("/practicas")
    public String crear(@Valid @ModelAttribute("practicaForm") PracticaForm form, BindingResult errores,
            Model model, RedirectAttributes redirect) {
        validarEstudiante(form, errores);
        if (!errores.hasErrors()) {
            try {
                Practica practica = practicaService.crear(form, form.getEstudianteId());
                redirect.addFlashAttribute("mensaje", "Práctica #" + practica.getId() + " registrada correctamente.");
                return "redirect:/profesor/practicas";
            } catch (ReglaNegocioException e) {
                errores.rejectValue(e.getCampo(), "regla", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.reject("integridad", "No se pudo guardar la práctica. Revisa los datos de empresa y jefe directo antes de reintentar.");
            }
        }
        prepararFormulario(model, null);
        return "practicas/formulario";
    }

    /** ACTUALIZAR: formulario con los datos actuales. */
    @GetMapping("/practicas/{id}/editar")
    public String editar(@PathVariable("id") Long id, Model model) {
        Practica practica = practicaService.obtener(id);
        model.addAttribute("practicaForm", practicaService.formularioDe(practica));
        prepararFormulario(model, id);
        return "practicas/formulario";
    }

    /** ACTUALIZAR: guarda los cambios. */
    @PostMapping("/practicas/{id}")
    public String actualizar(@PathVariable("id") Long id, @Valid @ModelAttribute("practicaForm") PracticaForm form,
            BindingResult errores, Model model, RedirectAttributes redirect) {
        validarEstudiante(form, errores);
        if (!errores.hasErrors()) {
            try {
                practicaService.actualizar(id, form);
                redirect.addFlashAttribute("mensaje", "Práctica #" + id + " actualizada correctamente.");
                return "redirect:/profesor/practicas/" + id;
            } catch (ReglaNegocioException e) {
                errores.rejectValue(e.getCampo(), "regla", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errores.reject("integridad", "No se pudo guardar la práctica. Revisa los datos de empresa y jefe directo antes de reintentar.");
            }
        }
        prepararFormulario(model, id);
        return "practicas/formulario";
    }

    /** ELIMINAR: primero se muestra una confirmación (un GET nunca borra datos). */
    @GetMapping("/practicas/{id}/eliminar")
    public String confirmarEliminacion(@PathVariable("id") Long id, Model model) {
        model.addAttribute("practica", practicaService.obtener(id));
        return "profesor/eliminar";
    }

    /** ELIMINAR: borra la práctica. Envers conserva una copia en el historial. */
    @PostMapping("/practicas/{id}/eliminar")
    public String eliminar(@PathVariable("id") Long id, RedirectAttributes redirect) {
        practicaService.eliminar(id);
        redirect.addFlashAttribute("mensaje", "Práctica #" + id + " eliminada. Queda registrada en el historial de auditoría.");
        return "redirect:/profesor/practicas";
    }

    /** AUDITORÍA: todas las versiones de una práctica. */
    @GetMapping("/practicas/{id}/historial")
    public String historial(@PathVariable("id") Long id, Model model) {
        model.addAttribute("practica", practicaService.obtener(id));
        model.addAttribute("cambios", auditoriaService.historialDe(id));
        return "profesor/historial";
    }

    /** AUDITORÍA: últimos cambios en todo el sistema (incluye prácticas eliminadas). */
    @GetMapping("/auditoria")
    public String auditoria(Model model) {
        model.addAttribute("cambios", auditoriaService.ultimosCambios(50));
        return "profesor/auditoria";
    }

    private void validarEstudiante(PracticaForm form, BindingResult errores) {
        if (form.getEstudianteId() == null) {
            errores.rejectValue("estudianteId", "requerido", "Debe seleccionar un estudiante");
        }
    }

    private void prepararFormulario(Model model, Long id) {
        model.addAttribute("titulo", id == null ? "Registrar práctica" : "Editar práctica #" + id);
        model.addAttribute("accion", id == null ? "/profesor/practicas" : "/profesor/practicas/" + id);
        model.addAttribute("urlVolver", id == null ? "/profesor/practicas" : "/profesor/practicas/" + id);
        model.addAttribute("esProfesor", true);
        model.addAttribute("estudiantes", personaService.listarEstudiantes());
        model.addAttribute("profesores", personaService.listarProfesores());
    }
}
