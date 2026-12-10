package sigclin.ms.citas.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Cuerpo de POST /api/cita/create.
 * Acepta el formato del frontend/monolito: { paciente: { idPaciente }, medico: { id }, hora, ... }
 * y también el formato plano anterior del microservicio: { pacienteId, medicoId, horaInicio, ... }.
 */
@Data
public class CitaRequestDTO {

    private PacienteRef paciente;
    private MedicoRef medico;
    private Long pacienteId;
    private Long medicoId;

    private String nombrePaciente;
    private LocalDate fecha;
    @JsonAlias("horaInicio")
    private LocalTime hora;
    private Integer duracionMinutos;
    private String tipoConsulta;

    @Data
    public static class PacienteRef {
        private Long idPaciente;
    }

    @Data
    public static class MedicoRef {
        private Long id;
    }

    public Long resolverPacienteId() {
        return paciente != null && paciente.getIdPaciente() != null ? paciente.getIdPaciente() : pacienteId;
    }

    public Long resolverMedicoId() {
        return medico != null && medico.getId() != null ? medico.getId() : medicoId;
    }
}
