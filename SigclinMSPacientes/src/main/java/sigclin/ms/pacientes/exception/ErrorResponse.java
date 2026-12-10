package sigclin.ms.pacientes.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Cuerpo estándar de error de los microservicios SIGCLIN.
 * El frontend muestra el campo "message".
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        String timestamp,
        int status,
        String error,
        String message,
        String path,
        String detail
) {
}
