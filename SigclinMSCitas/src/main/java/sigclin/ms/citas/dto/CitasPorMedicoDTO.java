package sigclin.ms.citas.dto;

/** Conteo interno por medicoId; el nombre se resuelve después en SigclinMSMedicos. */
public record CitasPorMedicoDTO(Long medicoId, Long cantidad) {
}
