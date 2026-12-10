package cl.ipss.practicas.auditoria;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Una "revisión" de Hibernate Envers: agrupa los cambios hechos en una misma transacción.
 * Además del número y la hora que Envers registra por defecto, guardamos el usuario que hizo el cambio,
 * así el historial responde las preguntas de auditoría: qué cambió, cuándo y quién lo hizo.
 */
@Entity
@Table(name = "revisiones")
@RevisionEntity(UsuarioRevisionListener.class)
@Getter
@Setter
public class Revision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    private Integer id;

    /** Momento del cambio en milisegundos (lo completa Envers). */
    @RevisionTimestamp
    @Column(name = "fecha_hora")
    private long timestamp;

    @Column(length = 50)
    private String usuario;

    public LocalDateTime getFecha() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault());
    }
}
