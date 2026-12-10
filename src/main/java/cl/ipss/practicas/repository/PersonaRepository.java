package cl.ipss.practicas.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.Persona;

/**
 * Consultas sobre TODAS las personas a la vez (estudiantes, profesores y jefes directos).
 * Gracias a la herencia JOINED, buscar por RUT o email en "personas" revisa a todos con una sola consulta.
 */
public interface PersonaRepository extends JpaRepository<Persona, Long> {

    Optional<Persona> findByRut(String rut);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
}
