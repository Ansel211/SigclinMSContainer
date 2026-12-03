package sigclin.ms.pacientes.service;

import sigclin.ms.pacientes.http.response.CitaByPacienteResponse;
import sigclin.ms.pacientes.model.Paciente;
import java.util.List;

public interface IPacienteService {
    List<Paciente> findAll();
    Paciente findById(Long id);
    void save(Paciente paciente);
    CitaByPacienteResponse findCitasByPacienteId(Long pacienteId);
}