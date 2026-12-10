package cl.ipss.practicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Supervisor directo del estudiante dentro de la empresa. Tabla "jefes_directos" (hereda de Persona).
 * Relación muchos-a-uno: una empresa puede tener varios jefes directos.
 */
@Entity
@Table(name = "jefes_directos")
@PrimaryKeyJoinColumn(name = "persona_id")
@Getter
@Setter
@NoArgsConstructor
public class JefeDirecto extends Persona {

    @NotBlank(message = "El cargo es obligatorio")
    @Column(nullable = false, length = 80)
    private String cargo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;
}
