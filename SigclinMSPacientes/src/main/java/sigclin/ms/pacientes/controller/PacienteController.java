package sigclin.ms.pacientes.controller;

import sigclin.ms.pacientes.model.Paciente;
import sigclin.ms.pacientes.service.IPacienteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/paciente")
public class PacienteController {

    @Autowired
    private IPacienteService pacienteService;

    @GetMapping("/all")
    public ResponseEntity<?> findAll() {
        return ResponseEntity.ok(pacienteService.findAll());
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public void savePaciente(@RequestBody Paciente paciente) {
        pacienteService.save(paciente);
    }

    @GetMapping("/search/{id}")
    public ResponseEntity<?> findById(@PathVariable Long id) {
        return ResponseEntity.ok(pacienteService.findById(id));
    }

    @GetMapping("/search-citas/{pacienteId}")
    public ResponseEntity<?> findCitasByPacienteId(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(pacienteService.findCitasByPacienteId(pacienteId));
    }
}