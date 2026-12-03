package sigclin.ms.citas.service;

import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CitaServiceImpl implements CitaService {

    @Autowired
    CitaRepository citaRepository;

    @Override
    public List<Cita> findAll() {
        return (List<Cita>) citaRepository.findAll();
    }

    @Override
    public Cita findById(Long id) {
        return citaRepository.findById(id).orElseThrow();
    }

    @Override
    public void save(Cita cita) {
        citaRepository.save(cita);
    }

    @Override
    public List<Cita> findByPacienteId(Long pacienteId) {
        return citaRepository.findAllByPacienteId(pacienteId);
    }
}