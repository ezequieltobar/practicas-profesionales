package cl.ipss.practicas.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Activa Spring Data JPA Auditing: completa automáticamente creadoPor, fechaCreacion,
 * modificadoPor y fechaModificacion en todas las entidades que extienden EntidadAuditable.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorActual")
public class AuditoriaConfig {

    /** Le dice a Spring Data quién es el "auditor" (el usuario que hace el cambio). */
    @Bean
    public AuditorAware<String> auditorActual() {
        return () -> Optional.of(UsuarioActual.nombre());
    }
}
