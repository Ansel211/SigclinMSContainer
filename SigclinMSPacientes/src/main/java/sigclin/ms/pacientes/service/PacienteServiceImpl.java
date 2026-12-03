package sigclin.ms.pacientes.service;

import sigclin.ms.pacientes.client.CitaClient;
import sigclin.ms.pacientes.dto.CitaDTO;
import sigclin.ms.pacientes.http.response.CitaByPacienteResponse;
import sigclin.ms.pacientes.model.Paciente;
import sigclin.ms.pacientes.repository.IPacienteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class PacienteServiceImpl implements IPacienteService {

    @Autowired
    private IPacienteRepository pacienteRepository;

    @Autowired
    private CitaClient citaClient;

    @Override
    public List<Paciente> findAll() {
        return (List<Paciente>) pacienteRepository.findAll();
    }

    @Override
    public Paciente findById(Long id) {
        return pacienteRepository.findById(id).orElseThrow();
    }

    @Override
    public void save(Paciente paciente) {
        pacienteRepository.save(paciente);
    }

    @Override
    public CitaByPacienteResponse findCitasByPacienteId(Long pacienteId) {
        // Consultar si existe el paciente
        Paciente paciente = pacienteRepository.findById(pacienteId).orElseThrow();
        // Obtener sus citas desde SigclinMSCitas vía OpenFeign
        List<CitaDTO> citaDTOList = citaClient.findAllCitaByPaciente(paciente.getId());

        return CitaByPacienteResponse.builder()
                .nombres(paciente.getNombres())
                .apellidos(paciente.getApellidos())
                .numDocumento(paciente.getNumDocumento())
                .citaDTOList(citaDTOList)
                .build();
    }
}