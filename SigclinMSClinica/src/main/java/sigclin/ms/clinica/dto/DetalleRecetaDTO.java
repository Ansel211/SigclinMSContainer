package sigclin.ms.clinica.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import sigclin.ms.clinica.model.DetalleReceta;

/** Medicamento de una receta (se usa tanto en la petición como en la respuesta). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class DetalleRecetaDTO {
    private Long id;
    private String medicamento;
    private String dosis;
    private String frecuencia;
    private String duracion;
    private String indicaciones;

    public static DetalleRecetaDTO from(DetalleReceta detalle) {
        return DetalleRecetaDTO.builder()
                .id(detalle.getId())
                .medicamento(detalle.getMedicamento())
                .dosis(detalle.getDosis())
                .frecuencia(detalle.getFrecuencia())
                .duracion(detalle.getDuracion())
                .indicaciones(detalle.getIndicaciones())
                .build();
    }
}
