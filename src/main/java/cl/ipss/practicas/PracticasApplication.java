package cl.ipss.practicas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del sistema de gestión de prácticas profesionales.
 * La autoconfiguración de Spring Boot prepara la conexión a MySQL, JPA, Thymeleaf y Spring Security.
 */
@SpringBootApplication
public class PracticasApplication {

    public static void main(String[] args) {
        SpringApplication.run(PracticasApplication.class, args);
    }
}
