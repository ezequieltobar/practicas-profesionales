package cl.ipss.practicas.validacion;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Comprueba el dígito verificador del RUT con el algoritmo "módulo 11":
 * se multiplican los dígitos de derecha a izquierda por 2, 3, 4, 5, 6, 7, 2, 3...,
 * se suma, y 11 menos el resto de dividir por 11 da el dígito (11 = 0 y 10 = K).
 */
public class RutValidator implements ConstraintValidator<Rut, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        if (valor == null || valor.isBlank()) {
            return true; // de los campos vacíos se encarga @NotBlank
        }
        return esValido(valor);
    }

    /** Deja el RUT en formato estándar: sin puntos, con guion y K mayúscula (ej: 15678432-K). */
    public static String normalizar(String rut) {
        String limpio = rut.replace(".", "").replace(" ", "").toUpperCase();
        if (!limpio.contains("-") && limpio.length() > 1) {
            limpio = limpio.substring(0, limpio.length() - 1) + "-" + limpio.charAt(limpio.length() - 1);
        }
        return limpio;
    }

    public static boolean esValido(String rut) {
        String limpio = normalizar(rut);
        if (!limpio.matches("^\\d{7,8}-[\\dK]$")) {
            return false;
        }
        String cuerpo = limpio.substring(0, limpio.indexOf('-'));
        char dv = limpio.charAt(limpio.length() - 1);
        return dv == calcularDigito(cuerpo);
    }

    static char calcularDigito(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resultado = 11 - (suma % 11);
        if (resultado == 11) {
            return '0';
        }
        if (resultado == 10) {
            return 'K';
        }
        return Character.forDigit(resultado, 10);
    }
}
