package sigclin.ms.clinica.repository.auditoria;

import org.springframework.data.jpa.repository.JpaRepository;
import sigclin.ms.clinica.model.auditoria.Evento;

public interface EventoRepository extends JpaRepository<Evento, Long> {
}
