package cl.ipss.practicas.model;

import java.time.LocalDate;

/**
 * Estado de una práctica. No se guarda en la base de datos: se calcula a partir de las fechas,
 * así nunca queda desactualizado (una práctica pasa a "Finalizada" sola cuando termina).
 */
public enum EstadoPractica {
    PLANIFICADA("Planificada"),
    EN_CURSO("En curso"),
    FINALIZADA("Finalizada");

    private final String etiqueta;

    EstadoPractica(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoPractica segun(LocalDate inicio, LocalDate termino, LocalDate hoy) {
        if (hoy.isBefore(inicio)) {
            return PLANIFICADA;
        }
        return hoy.isAfter(termino) ? FINALIZADA : EN_CURSO;
    }
}
