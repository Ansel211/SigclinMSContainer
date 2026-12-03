package sigclin.ms.citas.controller;

import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.service.CitaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/cita")
public class CitaController {

    @Autowired
    private CitaService citaService;

    @GetMapping("/all")
    public ResponseEntity<?> findAll() {
        return ResponseEntity.ok(citaService.findAll());
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public void saveCita(@RequestBody Cita cita) {
        citaService.save(cita);
    }

    @GetMapping("/search/{id}")
    public ResponseEntity<?> findById(@PathVariable Long id) {
        return ResponseEntity.ok(citaService.findById(id));
    }

    @GetMapping("/search-by-paciente/{pacienteId}")
    public ResponseEntity<?> findByPacienteId(@PathVariable Long pacienteId) {
        return ResponseEntity.ok(citaService.findByPacienteId(pacienteId));
    }
}