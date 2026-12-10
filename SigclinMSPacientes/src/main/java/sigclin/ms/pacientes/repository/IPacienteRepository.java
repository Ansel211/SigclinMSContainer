package sigclin.ms.pacientes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sigclin.ms.pacientes.model.Paciente;

@Repository
public interface IPacienteRepository extends JpaRepository<Paciente, Long> {
}
