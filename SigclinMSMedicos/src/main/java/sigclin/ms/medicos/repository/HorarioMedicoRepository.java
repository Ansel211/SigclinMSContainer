package sigclin.ms.medicos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sigclin.ms.medicos.model.HorarioMedico;

import java.util.List;

@Repository
public interface HorarioMedicoRepository extends JpaRepository<HorarioMedico, Long> {
    List<HorarioMedico> findByMedicoId(Long medicoId);
    List<HorarioMedico> findByMedicoIdAndDiaSemana(Long medicoId, Integer diaSemana);
}