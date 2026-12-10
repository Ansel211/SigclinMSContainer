package sigclin.ms.clinica.dto;

import lombok.Builder;
import lombok.Data;
import sigclin.ms.clinica.model.RecetaMedica;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Receta con el paciente y el médico anidados, como la devolvía el monolito. */
@Data
@Builder
public class RecetaResponseDTO {
    private Long id;
    private LocalDate fechaEmision;
    private LocalDateTime fechaFirma;
    private String diagnostico;
    private String indicacionesGenerales;
    private String codigoValidacion;
    private Boolean firmada;
    private Long pacienteId;
    private Long medicoId;
    private PacienteDTO paciente;
    private MedicoDTO medico;
    private List<DetalleRecetaDTO> detalles;

    public static RecetaResponseDTO from(RecetaMedica receta, PacienteDTO paciente, MedicoDTO medico) {
        return RecetaResponseDTO.builder()
                .id(receta.getId())
                .fechaEmision(receta.getFechaEmision())
                .fechaFirma(receta.getFechaFirma())
                .diagnostico(receta.getDiagnostico())
                .indicacionesGenerales(receta.getIndicacionesGenerales())
                .codigoValidacion(receta.getCodigoValidacion())
                .firmada(receta.getFirmada())
                .pacienteId(receta.getPacienteId())
                .medicoId(receta.getMedicoId())
                .paciente(paciente)
                .medico(medico)
                .detalles(receta.getDetalles().stream().map(DetalleRecetaDTO::from).toList())
                .build();
    }
}
