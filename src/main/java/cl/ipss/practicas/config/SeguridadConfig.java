package cl.ipss.practicas.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Seguridad y perfiles de usuario.
 *
 * Reglas de acceso por URL:
 *  - /estudiante/**  solo rol ESTUDIANTE (agregar y leer SUS prácticas).
 *  - /profesor/**    solo rol PROFESOR (CRUD completo de todas las prácticas e historial).
 *  - el resto exige haber iniciado sesión.
 * Además, @EnableMethodSecurity permite proteger métodos del Service con @PreAuthorize: aunque alguien
 * encontrara otra forma de llamarlos, actualizar y eliminar siguen siendo exclusivos del profesor.
 *
 * La protección CSRF queda activada (por defecto): Thymeleaf agrega el token a cada formulario.
 */
@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    @Bean
    public SecurityFilterChain filtroSeguridad(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/css/**", "/login", "/error").permitAll()
                        .requestMatchers("/estudiante/**").hasRole("ESTUDIANTE")
                        .requestMatchers("/profesor/**").hasRole("PROFESOR")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?salir")
                        .permitAll());
        return http.build();
    }

    /** BCrypt: cifrado de un solo sentido y con "sal", el estándar para guardar contraseñas. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
