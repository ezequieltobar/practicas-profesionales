package cl.ipss.practicas.validacion;

import java.time.LocalDate;

import cl.ipss.practicas.dto.PracticaForm;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Reglas de las fechas de una práctica:
 *  1. La fecha de término debe ser posterior a la de inicio.
 *  2. La práctica no puede durar más de 12 meses.
 * El error se asigna al campo fechaTermino para que el formulario lo muestre junto a ese campo.
 */
public class FechasPracticaValidator implements ConstraintValidator<FechasPractica, PracticaForm> {

    static final int DURACION_MAXIMA_MESES = 12;

    @Override
    public boolean isValid(PracticaForm form, ConstraintValidatorContext context) {
        LocalDate inicio = form.getFechaInicio();
        LocalDate termino = form.getFechaTermino();
        if (inicio == null || termino == null) {
            return true; // los campos vacíos los informa @NotNull
        }
        if (!termino.isAfter(inicio)) {
            return error(context, "La fecha de término debe ser posterior a la fecha de inicio");
        }
        if (termino.isAfter(inicio.plusMonths(DURACION_MAXIMA_MESES))) {
            return error(context, "La práctica no puede durar más de " + DURACION_MAXIMA_MESES + " meses");
        }
        return true;
    }

    private boolean error(ConstraintValidatorContext context, String mensaje) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(mensaje)
                .addPropertyNode("fechaTermino")
                .addConstraintViolation();
        return false;
    }
}
