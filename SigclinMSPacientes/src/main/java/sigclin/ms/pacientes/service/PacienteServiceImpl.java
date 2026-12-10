package sigclin.ms.pacientes.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import sigclin.ms.pacientes.client.CitaClient;
import sigclin.ms.pacientes.dto.CitaDTO;
import sigclin.ms.pacientes.exception.ResourceNotFoundException;
import sigclin.ms.pacientes.http.response.CitaByPacienteResponse;
import sigclin.ms.pacientes.model.Paciente;
import sigclin.ms.pacientes.repository.IPacienteRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PacienteServiceImpl implements IPacienteService {

    private final IPacienteRepository pacienteRepository;
    private final CitaClient citaClient;

    @Override
    public List<Paciente> findAll() {
        return pacienteRepository.findAll();
    }

    @Override
    public Paciente findById(Long id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Paciente no encontrado con id: " + id));
    }

    @Override
    @Transactional
    public Paciente save(Paciente paciente) {
        paciente.setIdPaciente(null);
        return pacienteRepository.save(paciente);
    }

    @Override
    @Transactional
    public Paciente update(Long id, Paciente datos) {
        Paciente paciente = findById(id);
        paciente.setNombres(datos.getNombres());
        paciente.setApellidoPaterno(datos.getApellidoPaterno());
        paciente.setApellidoMaterno(datos.getApellidoMaterno());
        paciente.setNumDocumento(datos.getNumDocumento());
        paciente.setTelefono(datos.getTelefono());
        paciente.setDireccion(datos.getDireccion());
        paciente.setFechaNacimiento(datos.getFechaNacimiento());
        return pacienteRepository.save(paciente);
    }

    /**
     * En el monolito la FK de citas impedía borrar un paciente con citas.
     * Como ahora las citas viven en otra base, la regla se valida consultando SigclinMSCitas.
     */
    @Override
    @Transactional
    public void delete(Long id) {
        Paciente paciente = findById(id);
        if (!obtenerCitas(id).isEmpty()) {
            throw new IllegalStateException("No se puede eliminar el paciente porque tiene citas asociadas.");
        }
        pacienteRepository.delete(paciente);
    }

    @Override
    public CitaByPacienteResponse findCitasByPacienteId(Long pacienteId) {
        Paciente paciente = findById(pacienteId);
        return CitaByPacienteResponse.builder()
                .idPaciente(paciente.getIdPaciente())
                .nombres(paciente.getNombres())
                .apellidoPaterno(paciente.getApellidoPaterno())
                .apellidoMaterno(paciente.getApellidoMaterno())
                .numDocumento(paciente.getNumDocumento())
                .citaDTOList(obtenerCitas(pacienteId))
                .build();
    }

    private List<CitaDTO> obtenerCitas(Long pacienteId) {
        try {
            List<CitaDTO> citas = citaClient.findAllCitaByPaciente(pacienteId);
            return citas != null ? citas : List.of();
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar las citas del paciente en el servicio de citas.", e);
        }
    }
}
