package sigclin.ms.citas.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sigclin.ms.citas.client.MedicoClient;
import sigclin.ms.citas.client.PacienteClient;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CitaServiceImpl implements CitaService {

    private final CitaRepository citaRepository;
    private final PacienteClient pacienteClient;
    private final MedicoClient medicoClient;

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
        try {
            pacienteClient.findById(cita.getPacienteId());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente no encontrado con ID: " + cita.getPacienteId());
        }

        try {
            medicoClient.findById(cita.getMedicoId());
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Médico no encontrado con ID: " + cita.getMedicoId());
        }

        citaRepository.save(cita);
    }

    @Override
    public List<Cita> findByPacienteId(Long pacienteId) {
        return citaRepository.findAllByPacienteId(pacienteId);
    }
}