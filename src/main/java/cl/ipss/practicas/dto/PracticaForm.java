package cl.ipss.practicas.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import cl.ipss.practicas.validacion.FechasPractica;
import cl.ipss.practicas.validacion.Rut;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos del formulario "Registrar / editar práctica".
 *
 * Es un DTO (objeto de transferencia): agrupa en un solo formulario los datos de la práctica,
 * la empresa y el jefe directo. El Service se encarga después de repartirlos en sus entidades.
 * Así el formulario nunca expone las entidades directamente (no se pueden modificar campos
 * que no están en el formulario, como el id o los datos de auditoría).
 */
@FechasPractica
@Getter
@Setter
@NoArgsConstructor
public class PracticaForm {

    // ----- Práctica -----
    /** Solo lo usa el profesor (registra prácticas en nombre de un estudiante). */
    private Long estudianteId;

    @NotNull(message = "Debe seleccionar un profesor supervisor")
    private Long profesorSupervisorId;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de término es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaTermino;

    @NotBlank(message = "Describa las actividades a realizar")
    @Size(min = 20, max = 2000, message = "La descripción debe tener entre 20 y 2000 caracteres")
    private String descripcionActividades;

    // ----- Empresa -----
    @NotBlank(message = "El RUT de la empresa es obligatorio")
    @Rut
    private String empresaRut;

    @NotBlank(message = "El nombre de la empresa es obligatorio")
    @Size(max = 120)
    private String empresaNombre;

    @NotBlank(message = "La dirección de la empresa es obligatoria")
    @Size(max = 200)
    private String empresaDireccion;

    @NotBlank(message = "El teléfono de la empresa es obligatorio")
    @Pattern(regexp = "^\\+?[0-9]{8,12}$", message = "El teléfono debe tener entre 8 y 12 dígitos")
    private String empresaTelefono;

    @Size(max = 80)
    private String empresaRubro;

    // ----- Jefe directo -----
    @NotBlank(message = "El nombre del jefe directo es obligatorio")
    @Size(max = 60)
    private String jefeNombre;

    @NotBlank(message = "El apellido del jefe directo es obligatorio")
    @Size(max = 60)
    private String jefeApellido;

    @NotBlank(message = "El RUT del jefe directo es obligatorio")
    @Rut
    private String jefeRut;

    @NotBlank(message = "El cargo del jefe directo es obligatorio")
    @Size(max = 80)
    private String jefeCargo;

    @NotBlank(message = "El correo del jefe directo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    @Size(max = 120, message = "El correo admite hasta 120 caracteres")
    private String jefeEmail;

    @Pattern(regexp = "^$|^\\+?[0-9]{8,12}$", message = "El teléfono debe tener entre 8 y 12 dígitos")
    private String jefeTelefono;
}
