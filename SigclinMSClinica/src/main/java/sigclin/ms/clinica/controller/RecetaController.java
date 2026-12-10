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
import sigclin.ms.clinica.dto.RecetaRequestDTO;
import sigclin.ms.clinica.dto.RecetaResponseDTO;
import sigclin.ms.clinica.service.RecetaService;

import java.util.List;

/** En el Gateway: /clinica/recetas/** */
@RestController
@RequestMapping("/api/clinica/recetas")
@RequiredArgsConstructor
public class RecetaController {

    private final RecetaService recetaService;

    @GetMapping
    public List<RecetaResponseDTO> listarTodas() {
        return recetaService.listarTodas();
    }

    @GetMapping("/paciente/{idPaciente}")
    public List<RecetaResponseDTO> listarPorPaciente(@PathVariable Long idPaciente) {
        return recetaService.listarPorPaciente(idPaciente);
    }

    @PostMapping
    public ResponseEntity<RecetaResponseDTO> emitirReceta(@RequestBody RecetaRequestDTO receta) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recetaService.emitir(receta));
    }
}
