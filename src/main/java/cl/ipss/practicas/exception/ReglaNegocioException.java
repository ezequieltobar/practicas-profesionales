package cl.ipss.practicas.exception;

import lombok.Getter;

/**
 * Una regla de negocio no se cumple (por ejemplo, fechas superpuestas con otra práctica del estudiante).
 * Indica el campo del formulario afectado, para mostrar el mensaje junto a ese campo.
 *
 * Es una RuntimeException: si se lanza dentro de un método @Transactional, Spring deshace (rollback)
 * todo lo que ese método alcanzó a guardar, y la base de datos queda como estaba.
 */
@Getter
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }
}
