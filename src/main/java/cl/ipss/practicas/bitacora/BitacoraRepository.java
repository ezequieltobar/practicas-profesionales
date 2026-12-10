package cl.ipss.practicas.bitacora;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * Repositorio de MongoDB. Funciona igual que los de JPA (save, findAll, consultas por nombre de método),
 * pero sobre la colección bitacora_accesos en vez de una tabla de MySQL.
 * Spring distingue a qué base pertenece cada repositorio por la clase que maneja: @Document = MongoDB, @Entity = MySQL.
 */
public interface BitacoraRepository extends MongoRepository<RegistroAcceso, String> {

    /** Los 50 accesos más recientes. */
    List<RegistroAcceso> findTop50ByOrderByFechaDesc();

    long countByExitosoFalse();
}
