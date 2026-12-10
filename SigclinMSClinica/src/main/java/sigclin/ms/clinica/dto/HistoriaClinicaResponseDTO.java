package sigclin.ms.clinica.dto;

import lombok.Builder;
import lombok.Data;
import sigclin.ms.clinica.model.HistoriaClinica;

import java.time.LocalDate;

/** Consulta de la historia clínica con el paciente y el médico anidados. */
@Data
@Builder
public class HistoriaClinicaResponseDTO {
    private Long id;
    private LocalDate fechaAtencion;
    private String anamnesis;
    private String diagnostico;
    private String tratamiento;
    private Long pacienteId;
    private Long medicoId;
    private PacienteDTO paciente;
    private MedicoDTO medico;

    public static HistoriaClinicaResponseDTO from(HistoriaClinica historia, PacienteDTO paciente, MedicoDTO medico) {
        return HistoriaClinicaResponseDTO.builder()
                .id(historia.getId())
                .fechaAtencion(historia.getFechaAtencion())
                .anamnesis(historia.getAnamnesis())
                .diagnostico(historia.getDiagnostico())
                .tratamiento(historia.getTratamiento())
                .pacienteId(historia.getPacienteId())
                .medicoId(historia.getMedicoId())
                .paciente(paciente)
                .medico(medico)
                .build();
    }
}
