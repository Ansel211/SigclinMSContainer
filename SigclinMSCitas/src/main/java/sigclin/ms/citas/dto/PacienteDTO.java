package sigclin.ms.citas.dto;
import lombok.Data;

@Data
public class PacienteDTO {
    private Long id;
    private String nombres;
    private String apellidos;
    private String numDocumento;
}