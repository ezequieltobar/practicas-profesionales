package cl.ipss.practicas.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Devuelve el nombre del usuario que inició sesión. Lo usan las dos herramientas de auditoría
 * (Spring Data Auditing y Envers) para registrar quién hizo cada cambio.
 * Si no hay sesión (por ejemplo, al cargar los datos de ejemplo al iniciar), se registra "sistema".
 */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static String nombre() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return "sistema";
        }
        return auth.getName();
    }
}
