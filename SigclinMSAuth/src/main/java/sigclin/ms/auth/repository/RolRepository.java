package sigclin.ms.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import sigclin.ms.auth.model.Rol;

@Repository
public interface RolRepository extends JpaRepository<Rol, Integer> {
}
