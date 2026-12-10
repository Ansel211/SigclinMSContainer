package sigclin.ms.citas.dto;
import lombok.Data;

@Data
public class MedicoDTO {
    private Long id;
    private String nombre;
    private String especialidad;
    private String disponibilidad;
}