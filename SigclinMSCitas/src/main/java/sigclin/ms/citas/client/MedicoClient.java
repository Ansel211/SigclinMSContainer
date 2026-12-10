package sigclin.ms.citas.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import sigclin.ms.citas.dto.HorarioMedicoDTO;
import sigclin.ms.citas.dto.MedicoDTO;

import java.util.List;

@FeignClient(name = "SigclinMSMedicos")
public interface MedicoClient {

    @GetMapping("/api/medico/all")
    List<MedicoDTO> findAll();

    @GetMapping("/api/medico/{id}")
    MedicoDTO findById(@PathVariable("id") Long id);

    @GetMapping("/api/medico/{id}/horarios")
    List<HorarioMedicoDTO> findHorarios(@PathVariable("id") Long id);

    @GetMapping("/api/medico/{id}/horarios/dia/{diaSemana}")
    List<HorarioMedicoDTO> findHorariosPorDia(@PathVariable("id") Long id,
                                              @PathVariable("diaSemana") Integer diaSemana);
}
