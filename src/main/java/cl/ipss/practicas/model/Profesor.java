package cl.ipss.practicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Profesor del colegio que supervisa prácticas. Tabla "profesores" (hereda de Persona). */
@Entity
@Table(name = "profesores")
@PrimaryKeyJoinColumn(name = "persona_id")
@Getter
@Setter
@NoArgsConstructor
public class Profesor extends Persona {

    @NotBlank(message = "La especialidad es obligatoria")
    @Column(nullable = false, length = 80)
    private String especialidad;
}
