package cl.ipss.practicas.bitacora;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import lombok.RequiredArgsConstructor;

/**
 * Perfil PROFESOR: consulta la bitácora de accesos guardada en MongoDB.
 * Al estar bajo /profesor/**, Spring Security ya exige el rol PROFESOR.
 * Solo existe con el perfil "mongo".
 */
@Controller
@Profile("mongo")
@RequiredArgsConstructor
public class BitacoraController {

    private final BitacoraRepository bitacoraRepository;

    @GetMapping("/profesor/bitacora")
    public String bitacora(Model model) {
        model.addAttribute("accesos", bitacoraRepository.findTop50ByOrderByFechaDesc());
        model.addAttribute("total", bitacoraRepository.count());
        model.addAttribute("fallidos", bitacoraRepository.countByExitosoFalse());
        return "profesor/bitacora";
    }
}
