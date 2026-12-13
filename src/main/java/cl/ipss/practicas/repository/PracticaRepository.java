package cl.ipss.practicas.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.ipss.practicas.model.Practica;

/**
 * Repositorio de prácticas. JpaRepository ya trae save, findById, findAll y delete (el CRUD básico);
 * aquí solo se agregan las consultas propias del sistema.
 *
 * @EntityGraph indica qué relaciones traer en la MISMA consulta (con JOIN). Sin esto, mostrar una lista
 * de 20 prácticas haría 1 consulta + 80 consultas extra (problema "N+1").
 */
public interface PracticaRepository extends JpaRepository<Practica, Long> {

    /** Todas las prácticas (vista del profesor), las más recientes primero. */
    @EntityGraph(attributePaths = { "estudiante", "empresa", "jefeDirecto", "profesorSupervisor" })
    List<Practica> findAllByOrderByFechaInicioDesc();

    /** Prácticas de un estudiante (su propia vista, o el filtro del profesor). */
    @EntityGraph(attributePaths = { "estudiante", "empresa", "jefeDirecto", "profesorSupervisor" })
    List<Practica> findByEstudianteIdOrderByFechaInicioDesc(Long estudianteId);

    /**
     * Búsqueda del profesor: filtra por estudiante (opcional) y por texto libre (opcional) que
     * coincida con el nombre/apellido del estudiante, la empresa o el jefe directo.
     * Ambos parámetros pueden ser null; :texto llega ya en minúsculas y con comodines (%).
     */
    @EntityGraph(attributePaths = { "estudiante", "empresa", "jefeDirecto", "profesorSupervisor" })
    @Query("""
            select p from Practica p
            where (:estudianteId is null or p.estudiante.id = :estudianteId)
              and (:texto is null
                   or lower(p.estudiante.nombre) like :texto
                   or lower(p.estudiante.apellido) like :texto
                   or lower(p.empresa.nombre) like :texto
                   or lower(p.jefeDirecto.nombre) like :texto
                   or lower(p.jefeDirecto.apellido) like :texto)
            order by p.fechaInicio desc
            """)
    List<Practica> buscar(@Param("estudianteId") Long estudianteId, @Param("texto") String texto);

    /** Una práctica con todos sus datos relacionados, para la vista de detalle y el formulario de edición. */
    @EntityGraph(attributePaths = { "estudiante", "empresa", "jefeDirecto", "profesorSupervisor" })
    @Query("select p from Practica p where p.id = :id")
    Optional<Practica> buscarConDetalle(@Param("id") Long id);

    /**
     * ¿El estudiante ya tiene otra práctica cuyas fechas se crucen con [inicio, termino]?
     * Dos rangos se superponen cuando uno empieza antes de que el otro termine y viceversa.
     * excluirId permite ignorar la propia práctica al editarla (se pasa -1 al crear una nueva).
     */
    @Query("""
            select case when count(p) > 0 then true else false end
            from Practica p
            where p.estudiante.id = :estudianteId
              and p.id <> :excluirId
              and p.fechaInicio <= :termino
              and p.fechaTermino >= :inicio
            """)
    boolean existeSuperpuesta(@Param("estudianteId") Long estudianteId,
            @Param("excluirId") Long excluirId,
            @Param("inicio") LocalDate inicio,
            @Param("termino") LocalDate termino);
}
