package cl.ipss.practicas.validacion;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Validación personalizada: el texto debe ser un RUT chileno con dígito verificador correcto.
 * Acepta "12.345.678-5" o "12345678-5". Un valor vacío lo revisa @NotBlank, no esta anotación.
 */
@Documented
@Constraint(validatedBy = RutValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface Rut {

    String message() default "El RUT no es válido (revise el dígito verificador)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
