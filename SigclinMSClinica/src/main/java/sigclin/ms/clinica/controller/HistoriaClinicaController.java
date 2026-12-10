package sigclin.ms.clinica.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sigclin.ms.clinica.dto.HistoriaClinicaRequestDTO;
import sigclin.ms.clinica.dto.HistoriaClinicaResponseDTO;
import sigclin.ms.clinica.service.HistoriaClinicaService;

import java.util.List;

/** En el Gateway: /clinica/historias-clinicas/** */
@RestController
@RequestMapping("/api/clinica/historias-clinicas")
@RequiredArgsConstructor
public class HistoriaClinicaController {

    private final HistoriaClinicaService historiaClinicaService;

    @GetMapping
    public List<HistoriaClinicaResponseDTO> listarTodas() {
        return historiaClinicaService.listarTodas();
    }

    @GetMapping("/paciente/{idPaciente}")
    public List<HistoriaClinicaResponseDTO> listarPorPaciente(@PathVariable Long idPaciente) {
        return historiaClinicaService.listarPorPaciente(idPaciente);
    }

    @PostMapping
    public ResponseEntity<HistoriaClinicaResponseDTO> registrarHistoria(@RequestBody HistoriaClinicaRequestDTO historia) {
        return ResponseEntity.status(HttpStatus.CREATED).body(historiaClinicaService.registrar(historia));
    }
}
