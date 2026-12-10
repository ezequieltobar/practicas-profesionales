package cl.ipss.practicas.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.Profesor;

public interface ProfesorRepository extends JpaRepository<Profesor, Long> {

    List<Profesor> findAllByOrderByApellidoAscNombreAsc();
}
