package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * Receta que envía el frontend:
 * {@code { fechaEmision, diagnostico, indicacionesGenerales, paciente: { idPaciente }, medico: { id }, detalles: [...] }}.
 * También acepta pacienteId/medicoId planos.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RecetaRequestDTO {

    private LocalDate fechaEmision;
    private String diagnostico;
    private String indicacionesGenerales;

    private PacienteRefDTO paciente;
    private MedicoRefDTO medico;
    private Long pacienteId;
    private Long medicoId;

    private List<DetalleRecetaDTO> detalles;

    public Long resolverPacienteId() {
        return paciente != null && paciente.getIdPaciente() != null ? paciente.getIdPaciente() : pacienteId;
    }

    public Long resolverMedicoId() {
        return medico != null && medico.getId() != null ? medico.getId() : medicoId;
    }
}
