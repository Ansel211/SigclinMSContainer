package sigclin.ms.pacientes.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/** Cita tal como la devuelve SigclinMSCitas (/api/cita/search-by-paciente). */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CitaDTO {
    private Long id;
    private LocalDate fecha;
    @JsonAlias("horaInicio")
    private LocalTime hora;
    private Integer duracionMinutos;
    private String tipoConsulta;
    private String estado;
    private Long pacienteId;
    private Long medicoId;
}
