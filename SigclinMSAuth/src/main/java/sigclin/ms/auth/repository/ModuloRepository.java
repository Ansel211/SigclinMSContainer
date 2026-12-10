package sigclin.ms.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import sigclin.ms.auth.model.Modulo;

import java.util.List;

@Repository
public interface ModuloRepository extends JpaRepository<Modulo, Integer> {
    @Query("SELECT m FROM Rol r JOIN r.modulos m WHERE r.idRol = :rolId AND m.activo = true ORDER BY m.ordenOpcion ASC")
    List<Modulo> findByRolId(@Param("rolId") Integer rolId);
}