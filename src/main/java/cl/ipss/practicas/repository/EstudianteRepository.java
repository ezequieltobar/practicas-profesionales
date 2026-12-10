package cl.ipss.practicas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.Estudiante;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

    List<Estudiante> findAllByOrderByApellidoAscNombreAsc();
}
