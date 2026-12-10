package sigclin.ms.clinica.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import sigclin.ms.clinica.model.RecetaMedica;

import java.util.List;

public interface RecetaMedicaRepository extends JpaRepository<RecetaMedica, Long> {

    @EntityGraph(attributePaths = "detalles")
    List<RecetaMedica> findAllByOrderByFechaEmisionDescIdDesc();

    @EntityGraph(attributePaths = "detalles")
    List<RecetaMedica> findByPacienteIdOrderByFechaEmisionDescIdDesc(Long pacienteId);
}
