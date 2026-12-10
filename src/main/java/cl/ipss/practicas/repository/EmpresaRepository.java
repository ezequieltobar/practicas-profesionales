package cl.ipss.practicas.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.ipss.practicas.model.Empresa;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    /** Spring Data genera la consulta a partir del nombre del método: select ... where rut = ? */
    Optional<Empresa> findByRut(String rut);
}
