package cl.ipss.practicas.model;

import cl.ipss.practicas.validacion.Rut;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos comunes de todas las personas del sistema: estudiantes, profesores y jefes directos.
 *
 * Estrategia de herencia JOINED: esta clase se guarda en la tabla "personas" y cada subclase
 * tiene su propia tabla (estudiantes, profesores, jefes_directos) unida por la misma clave primaria.
 * Se eligió JOINED porque:
 *  - no deja columnas vacías (con SINGLE_TABLE, un estudiante tendría "cargo" o "especialidad" en null);
 *  - permite que el RUT y el email sean únicos entre TODAS las personas, con una sola restricción;
 *  - otras tablas pueden apuntar a una subclase concreta (por ejemplo, practicas.estudiante_id).
 */
@Entity
@Table(name = "personas")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
public abstract class Persona extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 60, message = "El nombre admite hasta 60 caracteres")
    @Column(nullable = false, length = 60)
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio")
    @Size(max = 60, message = "El apellido admite hasta 60 caracteres")
    @Column(nullable = false, length = 60)
    private String apellido;

    /** RUT chileno con dígito verificador válido, guardado sin puntos (ej: 12345678-5). */
    @NotBlank(message = "El RUT es obligatorio")
    @Rut
    @Column(nullable = false, unique = true, length = 12)
    private String rut;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 120)
    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Pattern(regexp = "^\\+?[0-9]{8,12}$", message = "El teléfono debe tener entre 8 y 12 dígitos")
    @Column(length = 15)
    private String telefono;

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }
}
