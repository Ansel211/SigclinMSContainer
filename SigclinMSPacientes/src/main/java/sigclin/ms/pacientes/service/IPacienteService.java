package sigclin.ms.pacientes.service;

import sigclin.ms.pacientes.http.response.CitaByPacienteResponse;
import sigclin.ms.pacientes.model.Paciente;

import java.util.List;

public interface IPacienteService {

    List<Paciente> findAll();

    Paciente findById(Long id);

    Paciente save(Paciente paciente);

    Paciente update(Long id, Paciente datos);

    void delete(Long id);

    CitaByPacienteResponse findCitasByPacienteId(Long pacienteId);
}
