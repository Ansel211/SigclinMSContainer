package sigclin.ms.pacientes.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sigclin.ms.pacientes.http.response.CitaByPacienteResponse;
import sigclin.ms.pacientes.model.Paciente;
import sigclin.ms.pacientes.service.IPacienteService;

import java.util.List;

/** Vía Gateway: /paciente/** */
@RestController
@RequestMapping("/api/paciente")
@RequiredArgsConstructor
public class PacienteController {

    private final IPacienteService pacienteService;

    @GetMapping("/all")
    public List<Paciente> findAll() {
        return pacienteService.findAll();
    }

    @PostMapping("/create")
    public ResponseEntity<Paciente> savePaciente(@RequestBody Paciente paciente) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pacienteService.save(paciente));
    }

    @GetMapping("/search/{id}")
    public Paciente findById(@PathVariable Long id) {
        return pacienteService.findById(id);
    }

    @GetMapping("/search-citas/{pacienteId}")
    public CitaByPacienteResponse findCitasByPacienteId(@PathVariable Long pacienteId) {
        return pacienteService.findCitasByPacienteId(pacienteId);
    }

    @PutMapping("/{id}")
    public Paciente updatePaciente(@PathVariable Long id, @RequestBody Paciente paciente) {
        return pacienteService.update(id, paciente);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePaciente(@PathVariable Long id) {
        pacienteService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
