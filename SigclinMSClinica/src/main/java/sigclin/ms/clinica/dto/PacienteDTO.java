package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalDate;

/** Paciente tal como lo devuelve SigclinMSPacientes. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class PacienteDTO {
    private Long idPaciente;
    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String numDocumento;
    private String telefono;
    private String direccion;
    private LocalDate fechaNacimiento;
}
