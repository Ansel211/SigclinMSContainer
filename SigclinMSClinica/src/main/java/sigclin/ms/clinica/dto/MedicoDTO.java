package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Médico tal como lo devuelve SigclinMSMedicos. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicoDTO {
    private Long id;
    private String nombre;
    private String especialidad;
    private String disponibilidad;
}
