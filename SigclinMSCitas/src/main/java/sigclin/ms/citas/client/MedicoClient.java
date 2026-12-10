package sigclin.ms.citas.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sigclin.ms.citas.dto.MedicoDTO;

@FeignClient(name = "SigclinMSMedicos")
public interface MedicoClient {
    @GetMapping("/api/medico/{id}")
    MedicoDTO findById(@PathVariable("id") Long id);
}