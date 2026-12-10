package cl.ipss.practicas.bitacora;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Escucha los eventos de inicio de sesión que publica Spring Security y los guarda en MongoDB.
 * Solo existe con el perfil "mongo" (@Profile): sin ese perfil, la aplicación no usa MongoDB.
 *
 * Si MongoDB no está disponible, el error se registra en el log pero NO impide iniciar sesión:
 * la bitácora es información complementaria y no debe bloquear el sistema principal.
 */
@Component
@Profile("mongo")
@RequiredArgsConstructor
public class BitacoraAccesosListener {

    private static final Logger log = LoggerFactory.getLogger(BitacoraAccesosListener.class);

    private final BitacoraRepository bitacoraRepository;

    @EventListener
    public void accesoExitoso(AuthenticationSuccessEvent evento) {
        Authentication auth = evento.getAuthentication();
        String rol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.replace("ROLE_", ""))
                .findFirst().orElse("-");
        guardar(new RegistroAcceso(auth.getName(), rol, true, ip(auth)));
    }

    @EventListener
    public void accesoFallido(AbstractAuthenticationFailureEvent evento) {
        Authentication auth = evento.getAuthentication();
        guardar(new RegistroAcceso(auth.getName(), "-", false, ip(auth)));
    }

    private void guardar(RegistroAcceso registro) {
        try {
            bitacoraRepository.save(registro);
        } catch (RuntimeException e) {
            log.warn("No se pudo guardar el acceso de '{}' en MongoDB: {}", registro.getUsuario(), e.getMessage());
        }
    }

    private static String ip(Authentication auth) {
        return auth.getDetails() instanceof WebAuthenticationDetails detalles ? detalles.getRemoteAddress() : "-";
    }
}
