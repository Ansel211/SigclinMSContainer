package sigclin.ms.pacientes.http.response;

import sigclin.ms.pacientes.dto.CitaDTO;
import lombok.*;
import java.util.List;

@Data @Builder
@AllArgsConstructor @NoArgsConstructor
public class CitaByPacienteResponse {
    private String nombres;
    private String apellidos;
    private String numDocumento;
    private List<CitaDTO> citaDTOList;
}