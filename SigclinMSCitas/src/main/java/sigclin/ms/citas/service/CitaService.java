package sigclin.ms.citas.service;

import sigclin.ms.citas.model.Cita;
import java.util.List;

public interface CitaService {
    List<Cita> findAll();
    Cita findById(Long id);
    void save(Cita cita);
    List<Cita> findByPacienteId(Long pacienteId);
}