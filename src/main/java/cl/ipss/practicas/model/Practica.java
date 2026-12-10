package cl.ipss.practicas.model;

import java.time.LocalDate;

import org.hibernate.envers.Audited;
import org.hibernate.envers.RelationTargetAuditMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Registro de una práctica profesional. Es la entidad central del sistema.
 *
 * Relaciones (todas muchos-a-uno, guardadas como claves foráneas):
 *  - estudiante:          quien realiza la práctica.
 *  - empresa:             dónde la realiza.
 *  - jefeDirecto:         su supervisor dentro de la empresa.
 *  - profesorSupervisor:  el profesor del colegio que hace el seguimiento.
 *
 * Se cargan en modo LAZY (solo cuando se necesitan) y el repositorio usa @EntityGraph para traer
 * todo en una sola consulta cuando se muestra la información.
 *
 * @Audited (Hibernate Envers): cada creación, modificación o eliminación guarda una copia en la tabla
 * practicas_historial junto al usuario y la hora del cambio (ver auditoria/Revision).
 */
@Entity
@Table(name = "practicas", indexes = {
        @Index(name = "idx_practicas_estudiante", columnList = "estudiante_id"),
        @Index(name = "idx_practicas_fechas", columnList = "fecha_inicio, fecha_termino")
})
@Audited
@Getter
@Setter
@NoArgsConstructor
public class Practica extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private Estudiante estudiante;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jefe_directo_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private JefeDirecto jefeDirecto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profesor_supervisor_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    private Profesor profesorSupervisor;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_termino", nullable = false)
    private LocalDate fechaTermino;

    @Column(name = "descripcion_actividades", nullable = false, length = 2000)
    private String descripcionActividades;

    /** Estado calculado según la fecha de hoy (no es una columna). */
    public EstadoPractica getEstado() {
        return EstadoPractica.segun(fechaInicio, fechaTermino, LocalDate.now());
    }
}
