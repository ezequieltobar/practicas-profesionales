package cl.ipss.practicas.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.ipss.practicas.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    /** Trae el usuario junto con su persona (estudiante o profesor) en una sola consulta. */
    @Query("select u from Usuario u join fetch u.persona where u.username = :username")
    Optional<Usuario> buscarConPersona(@Param("username") String username);
}
