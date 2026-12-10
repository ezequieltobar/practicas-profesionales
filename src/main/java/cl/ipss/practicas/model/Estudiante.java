package cl.ipss.practicas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Estudiante egresado que realiza la práctica. Tabla "estudiantes" (hereda de Persona). */
@Entity
@Table(name = "estudiantes")
@PrimaryKeyJoinColumn(name = "persona_id")
@Getter
@Setter
@NoArgsConstructor
public class Estudiante extends Persona {

    @NotBlank(message = "La carrera es obligatoria")
    @Column(nullable = false, length = 80)
    private String carrera;

    @NotNull(message = "El año de egreso es obligatorio")
    @Min(value = 2000, message = "El año de egreso no es válido")
    @Max(value = 2100, message = "El año de egreso no es válido")
    @Column(name = "anio_egreso", nullable = false)
    private Integer anioEgreso;
}
