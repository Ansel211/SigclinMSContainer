package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDate;

/**
 * Consulta que envía el frontend:
 * {@code { fechaAtencion, anamnesis, diagnostico, tratamiento, paciente: { idPaciente }, medico: { id } }}.
 * También acepta pacienteId/medicoId planos.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HistoriaClinicaRequestDTO {

    private LocalDate fechaAtencion;
    private String anamnesis;
    private String diagnostico;
    private String tratamiento;

    private PacienteRefDTO paciente;
    private MedicoRefDTO medico;
    private Long pacienteId;
    private Long medicoId;

    public Long resolverPacienteId() {
        return paciente != null && paciente.getIdPaciente() != null ? paciente.getIdPaciente() : pacienteId;
    }

    public Long resolverMedicoId() {
        return medico != null && medico.getId() != null ? medico.getId() : medicoId;
    }
}
