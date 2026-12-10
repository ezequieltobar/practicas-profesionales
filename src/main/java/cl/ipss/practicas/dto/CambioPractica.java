package cl.ipss.practicas.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Una fila del historial de auditoría: cómo quedó una práctica después de un cambio,
 * quién lo hizo, cuándo y de qué tipo fue (creación, modificación o eliminación).
 */
public record CambioPractica(
        Integer revision,
        LocalDateTime fecha,
        String usuario,
        String tipo,
        Long practicaId,
        String estudiante,
        String empresa,
        String profesorSupervisor,
        LocalDate fechaInicio,
        LocalDate fechaTermino,
        String descripcion) {
}
