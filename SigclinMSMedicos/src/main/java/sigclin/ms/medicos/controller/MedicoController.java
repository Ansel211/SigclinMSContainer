package sigclin.ms.medicos.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sigclin.ms.medicos.model.HorarioMedico;
import sigclin.ms.medicos.model.Medico;
import sigclin.ms.medicos.repository.HorarioMedicoRepository;
import sigclin.ms.medicos.repository.MedicoRepository;

import java.util.List;

@RestController
@RequestMapping("/api/medico")
@RequiredArgsConstructor
public class MedicoController {

    private final MedicoRepository medicoRepository;
    private final HorarioMedicoRepository horarioMedicoRepository;

    @GetMapping("/all")
    public List<Medico> listar() {
        return medicoRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Medico> obtenerPorId(@PathVariable Long id) {
        return medicoRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/save")
    public Medico guardar(@RequestBody Medico medico) {
        return medicoRepository.save(medico);
    }

    // Endpoints de horarios (consumidos por frontend y por SigclinMSCitas vía OpenFeign)
    @GetMapping("/{id}/horarios")
    public List<HorarioMedico> listarHorariosPorMedico(@PathVariable Long id) {
        return horarioMedicoRepository.findByMedicoId(id);
    }

    @GetMapping("/{id}/horarios/dia/{diaSemana}")
    public List<HorarioMedico> listarHorariosPorMedicoYDia(
            @PathVariable Long id,
            @PathVariable Integer diaSemana) {
        return horarioMedicoRepository.findByMedicoIdAndDiaSemana(id, diaSemana);
    }

    @PostMapping("/{id}/horarios")
    public ResponseEntity<HorarioMedico> crearHorario(
            @PathVariable Long id,
            @RequestBody HorarioMedico horario) {
        return medicoRepository.findById(id)
                .map(medico -> {
                    horario.setMedico(medico);
                    return ResponseEntity.ok(horarioMedicoRepository.save(horario));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}