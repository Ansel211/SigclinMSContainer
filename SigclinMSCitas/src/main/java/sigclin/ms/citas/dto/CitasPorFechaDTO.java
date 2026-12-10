package sigclin.ms.citas.dto;

import java.time.LocalDate;

/** Reporte: cantidad de citas por fecha ("yyyy-MM-dd"). */
public record CitasPorFechaDTO(String fecha, Long cantidad) {

    /** Usado por la consulta JPQL agrupada de CitaRepository. */
    public CitasPorFechaDTO(LocalDate fecha, Long cantidad) {
        this(fecha != null ? fecha.toString() : null, cantidad);
    }
}
