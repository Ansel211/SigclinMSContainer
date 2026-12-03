package sigclin.ms.pacientes.repository;

import sigclin.ms.pacientes.model.Paciente;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IPacienteRepository extends CrudRepository<Paciente, Long> {
}