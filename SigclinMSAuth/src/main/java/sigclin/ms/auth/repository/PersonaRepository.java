package sigclin.ms.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sigclin.ms.auth.model.Persona;

@Repository
public interface PersonaRepository extends JpaRepository<Persona, Long> {
    boolean existsByNumeroDocumento(String numeroDocumento);
}
