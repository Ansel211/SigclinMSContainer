package sigclin.ms.clinica.repository.auditoria;

import org.springframework.data.jpa.repository.JpaRepository;
import sigclin.ms.clinica.model.auditoria.Cambio;

import java.util.List;

public interface CambioRepository extends JpaRepository<Cambio, Long> {

    List<Cambio> findByEventoIdEvento(Long idEvento);
}
