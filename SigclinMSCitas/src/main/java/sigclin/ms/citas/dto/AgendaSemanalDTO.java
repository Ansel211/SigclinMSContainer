package sigclin.ms.citas.dto;

import java.util.List;

/** Mismo JSON que el monolito: { turnos: [...], citas: [...] }. */
public record AgendaSemanalDTO(List<TurnoDTO> turnos, List<CitaBloqueDTO> citas) {

    /** horaInicio / horaFin en formato "HH:mm". */
    public record TurnoDTO(Integer diaSemana, String horaInicio, String horaFin) {
    }

    /** fecha "yyyy-MM-dd", horaInicio "HH:mm", paciente = nombre a mostrar. */
    public record CitaBloqueDTO(Long id, String fecha, String horaInicio, Integer duracionMinutos,
                                String paciente, String tipoConsulta, String estado) {
    }
}
