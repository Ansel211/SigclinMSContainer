package sigclin.ms.citas.dto;

import lombok.Builder;
import lombok.Data;
import sigclin.ms.citas.model.Cita;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Misma forma JSON que la Cita del monolito (paciente y médico anidados),
 * más los ids planos pacienteId/medicoId.
 */
@Data
@Builder
public class CitaResponseDTO {
    private Long id;
    private String nombrePaciente;
    private String tipoConsulta;
    private LocalDate fecha;
    private LocalTime hora;
    private Integer duracionMinutos;
    private String estado;
    private Long pacienteId;
    private Long medicoId;
    private PacienteDTO paciente;
    private MedicoDTO medico;

    public static CitaResponseDTO from(Cita cita, PacienteDTO paciente, MedicoDTO medico) {
        return CitaResponseDTO.builder()
                .id(cita.getId())
                .nombrePaciente(cita.getNombrePaciente())
                .tipoConsulta(cita.getTipoConsulta())
                .fecha(cita.getFecha())
                .hora(cita.getHora())
                .duracionMinutos(cita.getDuracionMinutos())
                .estado(cita.getEstado())
                .pacienteId(cita.getPacienteId())
                .medicoId(cita.getMedicoId())
                .paciente(paciente)
                .medico(medico)
                .build();
    }
}
