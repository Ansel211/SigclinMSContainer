package sigclin.ms.citas.dto;

/** Reporte: cantidad de citas por médico (mismo JSON que el monolito). */
public record NCitasXMedicoDTO(String nombreMedico, Long cantidadCitas) {
}
