package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** Referencia que envía el frontend: {@code medico: { id }}. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicoRefDTO {
    private Long id;
}
