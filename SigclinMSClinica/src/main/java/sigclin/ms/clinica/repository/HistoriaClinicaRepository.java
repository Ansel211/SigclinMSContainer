package sigclin.ms.clinica.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sigclin.ms.clinica.model.HistoriaClinica;

import java.util.List;

public interface HistoriaClinicaRepository extends JpaRepository<HistoriaClinica, Long> {

    List<HistoriaClinica> findAllByOrderByFechaAtencionDescIdDesc();

    List<HistoriaClinica> findByPacienteIdOrderByFechaAtencionDescIdDesc(Long pacienteId);
}
