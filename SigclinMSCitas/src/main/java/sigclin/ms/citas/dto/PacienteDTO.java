package sigclin.ms.citas.dto;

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

    /** "Nombres ApellidoPaterno", como lo armaba el monolito. */
    public String nombreCorto() {
        String n = nombres != null ? nombres : "";
        String a = apellidoPaterno != null ? apellidoPaterno : "";
        return (n + " " + a).trim();
    }
}
