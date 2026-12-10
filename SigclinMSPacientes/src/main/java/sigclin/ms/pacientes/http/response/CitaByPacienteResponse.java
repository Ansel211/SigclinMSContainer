package sigclin.ms.pacientes.http.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import sigclin.ms.pacientes.dto.CitaDTO;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CitaByPacienteResponse {
    private Long idPaciente;
    private String nombres;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String numDocumento;
    private List<CitaDTO> citaDTOList;
}
