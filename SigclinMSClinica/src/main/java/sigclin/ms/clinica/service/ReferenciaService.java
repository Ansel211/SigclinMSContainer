package sigclin.ms.clinica.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sigclin.ms.clinica.client.MedicoClient;
import sigclin.ms.clinica.client.PacienteClient;
import sigclin.ms.clinica.dto.MedicoDTO;
import sigclin.ms.clinica.dto.PacienteDTO;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Consulta pacientes y médicos en SigclinMSPacientes y SigclinMSMedicos. */
@Service
@RequiredArgsConstructor
public class ReferenciaService {

    private static final Logger log = LoggerFactory.getLogger(ReferenciaService.class);

    private final PacienteClient pacienteClient;
    private final MedicoClient medicoClient;

    /** Para registrar: si no existe es un error del usuario (400); si el servicio no responde, 503. */
    public PacienteDTO buscarPaciente(Long id) {
        return buscar(() -> pacienteClient.findById(id), "pacientes", "El paciente seleccionado no existe.");
    }

    public MedicoDTO buscarMedico(Long id) {
        return buscar(() -> medicoClient.findById(id), "médicos", "El médico seleccionado no existe.");
    }

    /** Para listados: si el otro servicio falla se responde igual, sin los datos anidados. */
    public PacienteDTO pacienteSiDisponible(Long id) {
        return intentar(() -> pacienteClient.findById(id), "paciente " + id);
    }

    public Map<Long, PacienteDTO> pacientesPorId() {
        return aMapa(intentar(pacienteClient::findAll, "listado de pacientes"), PacienteDTO::getIdPaciente);
    }

    public Map<Long, MedicoDTO> medicosPorId() {
        return aMapa(intentar(medicoClient::findAll, "listado de médicos"), MedicoDTO::getId);
    }

    private static <T> T buscar(Supplier<T> llamada, String servicio, String noExiste) {
        T valor;
        try {
            valor = llamada.get();
        } catch (FeignException.NotFound e) {
            throw new IllegalArgumentException(noExiste);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo comunicar con el servicio de " + servicio + ".", e);
        }
        if (valor == null) {
            throw new IllegalArgumentException(noExiste);
        }
        return valor;
    }

    private static <T> T intentar(Supplier<T> llamada, String descripcion) {
        try {
            return llamada.get();
        } catch (FeignException e) {
            log.warn("No se pudo obtener {}: {}", descripcion, e.getMessage());
            return null;
        }
    }

    private static <T> Map<Long, T> aMapa(List<T> elementos, Function<T, Long> id) {
        if (elementos == null) {
            return new HashMap<>();
        }
        return elementos.stream()
                .filter(e -> e != null && id.apply(e) != null)
                .collect(Collectors.toMap(id, Function.identity(), (a, b) -> a, HashMap::new));
    }
}
