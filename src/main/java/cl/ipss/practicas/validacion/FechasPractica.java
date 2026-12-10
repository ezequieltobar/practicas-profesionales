package cl.ipss.practicas.validacion;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Validación a nivel de clase: compara dos campos del formulario (fecha de inicio y de término).
 * Una anotación de campo no puede hacerlo, porque solo ve su propio valor.
 */
@Documented
@Constraint(validatedBy = FechasPracticaValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FechasPractica {

    String message() default "Las fechas de la práctica no son válidas";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
