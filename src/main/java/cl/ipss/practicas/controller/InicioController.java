package cl.ipss.practicas.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Página de inicio de sesión y redirección inicial según el perfil del usuario. */
@Controller
public class InicioController {

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    /** Después de iniciar sesión, cada perfil llega a su propia pantalla. */
    @GetMapping("/")
    public String inicio(Authentication autenticacion) {
        boolean esProfesor = autenticacion.getAuthorities().stream()
                .anyMatch(rol -> rol.getAuthority().equals("ROLE_PROFESOR"));
        return esProfesor ? "redirect:/profesor/practicas" : "redirect:/estudiante/practicas";
    }
}
