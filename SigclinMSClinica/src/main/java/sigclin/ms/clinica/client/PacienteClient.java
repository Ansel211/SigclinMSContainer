package sigclin.ms.clinica.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sigclin.ms.clinica.dto.PacienteDTO;

import java.util.List;

@FeignClient(name = "SigclinMSPacientes")
public interface PacienteClient {

    @GetMapping("/api/paciente/all")
    List<PacienteDTO> findAll();

    @GetMapping("/api/paciente/search/{id}")
    PacienteDTO findById(@PathVariable("id") Long id);
}
