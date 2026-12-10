package cl.ipss.practicas.config;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import lombok.RequiredArgsConstructor;

/**
 * Agrega a TODAS las páginas el dato "bitacoraActiva": así el menú muestra el enlace
 * "Bitácora (MongoDB)" solo cuando la aplicación se inició con el perfil "mongo".
 */
@ControllerAdvice
@RequiredArgsConstructor
public class DatosGlobalesVista {

    private final Environment environment;

    @ModelAttribute("bitacoraActiva")
    public boolean bitacoraActiva() {
        return environment.matchesProfiles("mongo");
    }
}
