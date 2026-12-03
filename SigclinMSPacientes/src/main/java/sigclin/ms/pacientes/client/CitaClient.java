package sigclin.ms.pacientes.client;

import sigclin.ms.pacientes.dto.CitaDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "SigclinMSCitas")
public interface CitaClient {
    @GetMapping("/api/cita/search-by-paciente/{pacienteId}")
    List<CitaDTO> findAllCitaByPaciente(@PathVariable Long pacienteId);
}