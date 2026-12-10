package sigclin.ms.citas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import sigclin.ms.citas.dto.CitasPorFechaDTO;
import sigclin.ms.citas.dto.CitasPorMedicoDTO;
import sigclin.ms.citas.model.Cita;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findAllByPacienteId(Long pacienteId);

    List<Cita> findByMedicoIdAndFecha(Long medicoId, LocalDate fecha);

    List<Cita> findByFechaBetween(LocalDate fechaInicio, LocalDate fechaFin);

    List<Cita> findByMedicoIdAndFechaBetween(Long medicoId, LocalDate fechaInicio, LocalDate fechaFin);

    long countByFecha(LocalDate fecha);

    @Query("SELECT new sigclin.ms.citas.dto.CitasPorMedicoDTO(c.medicoId, COUNT(c)) "
            + "FROM Cita c WHERE c.medicoId IS NOT NULL GROUP BY c.medicoId")
    List<CitasPorMedicoDTO> contarCitasPorMedico();

    @Query("SELECT new sigclin.ms.citas.dto.CitasPorFechaDTO(c.fecha, COUNT(c)) "
            + "FROM Cita c WHERE c.fecha IS NOT NULL GROUP BY c.fecha ORDER BY c.fecha ASC")
    List<CitasPorFechaDTO> contarCitasPorFecha();
}
