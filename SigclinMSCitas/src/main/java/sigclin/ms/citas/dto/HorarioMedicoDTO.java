package sigclin.ms.citas.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.LocalTime;

/** Turno de atención (horario_medico) devuelto por SigclinMSMedicos. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class HorarioMedicoDTO {
    private Long id;
    private Integer diaSemana; // 1=Lunes ... 7=Domingo
    private LocalTime horaInicio;
    private LocalTime horaFin;
}
