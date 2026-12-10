package sigclin.ms.clinica.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sigclin.ms.clinica.dto.MedicoDTO;

import java.util.List;

@FeignClient(name = "SigclinMSMedicos")
public interface MedicoClient {

    @GetMapping("/api/medico/all")
    List<MedicoDTO> findAll();

    @GetMapping("/api/medico/{id}")
    MedicoDTO findById(@PathVariable("id") Long id);
}
