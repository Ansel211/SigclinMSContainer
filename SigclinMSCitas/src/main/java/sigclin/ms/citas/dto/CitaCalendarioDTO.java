package sigclin.ms.citas.dto;

import java.time.LocalDateTime;

/** Evento del calendario (mismo JSON que el monolito). */
public record CitaCalendarioDTO(
        Long id,
        String title,
        LocalDateTime start,
        LocalDateTime end,
        String status,
        Long idMedico,
        String nombreMedico,
        String nombrePaciente
) {
}
