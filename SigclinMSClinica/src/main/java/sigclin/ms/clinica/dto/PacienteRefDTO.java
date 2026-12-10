package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Referencia que envía el frontend: {@code paciente: { idPaciente }}. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PacienteRefDTO {
    private Long idPaciente;
}
