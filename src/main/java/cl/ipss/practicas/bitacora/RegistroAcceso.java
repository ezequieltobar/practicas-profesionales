package cl.ipss.practicas.bitacora;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Documento de MongoDB (base NO relacional): un intento de inicio de sesión.
 *
 * Por qué este dato va en MongoDB y no en MySQL:
 *  - Son muchos registros, que solo se escriben y se consultan por fecha (nunca se modifican).
 *  - No tienen relaciones con otras tablas ni requieren transacciones.
 *  - El esquema es flexible: se podrían agregar campos (navegador, país...) sin alterar tablas.
 *
 * @Document indica la colección "bitacora_accesos". A diferencia de @Entity (JPA), no hay tabla
 * ni columnas fijas: cada registro se guarda como un documento JSON (BSON).
 */
@Document(collection = "bitacora_accesos")
@Getter
@Setter
@NoArgsConstructor
public class RegistroAcceso {

    /** MongoDB genera el id (ObjectId) automáticamente. */
    @Id
    private String id;

    @Indexed
    private String usuario;

    /** PROFESOR, ESTUDIANTE o "-" si el inicio de sesión falló. */
    private String rol;

    private boolean exitoso;

    private String ip;

    /**
     * Índice TTL ("time to live"): MongoDB borra solo los registros con más de 180 días.
     * Así la bitácora no crece sin límite y no hace falta programar una limpieza.
     */
    @Indexed(expireAfter = "180d")
    private Instant fecha;

    public RegistroAcceso(String usuario, String rol, boolean exitoso, String ip) {
        this.usuario = usuario;
        this.rol = rol;
        this.exitoso = exitoso;
        this.ip = ip;
        this.fecha = Instant.now();
    }

    /** Fecha en la zona horaria del servidor, para mostrarla en la página. */
    public LocalDateTime getFechaLocal() {
        return LocalDateTime.ofInstant(fecha, ZoneId.systemDefault());
    }
}
