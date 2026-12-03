package sigclin.ms.pacientes.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Data @Builder
@AllArgsConstructor @NoArgsConstructor
public class CitaDTO {
    private LocalDate fecha;
    private LocalTime horaInicio;
    private String estado;
    private Long pacienteId;
}