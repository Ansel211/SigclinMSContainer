package sigclin.ms.citas.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sigclin.ms.citas.dto.PacienteDTO;

@FeignClient(name = "SigclinMSPacientes")
public interface PacienteClient {
    @GetMapping("/api/paciente/search/{id}")
    PacienteDTO findById(@PathVariable("id") Long id);
}