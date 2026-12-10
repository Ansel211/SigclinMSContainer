package sigclin.ms.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sigclin.ms.auth.exception.ResourceNotFoundException;
import sigclin.ms.auth.model.Modulo;
import sigclin.ms.auth.model.Rol;
import sigclin.ms.auth.repository.ModuloRepository;
import sigclin.ms.auth.repository.RolRepository;
import sigclin.ms.auth.repository.UsuarioRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RolService {

    private final RolRepository rolRepository;
    private final ModuloRepository moduloRepository;
    private final UsuarioRepository usuarioRepository;

    public List<Rol> listar() {
        return rolRepository.findAll();
    }

    @Transactional
    public Rol crear(Rol rol) {
        validar(rol);
        rol.setIdRol(null);
        rol.setCodigo(rol.getCodigo().trim());
        rol.setDescripcion(rol.getDescripcion().trim());
        if (rol.getActivo() == null) {
            rol.setActivo(true);
        }
        rol.setModulos(resolverModulos(rol.getModulos()));
        return rolRepository.save(rol);
    }

    @Transactional
    public Rol actualizar(Integer id, Rol datos) {
        validar(datos);
        Rol rol = rolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rol no encontrado con id: " + id));
        rol.setCodigo(datos.getCodigo().trim());
        rol.setDescripcion(datos.getDescripcion().trim());
        if (datos.getActivo() != null) {
            rol.setActivo(datos.getActivo());
        }
        // Actualiza la tabla intermedia rol_modulo
        if (datos.getModulos() != null) {
            rol.setModulos(resolverModulos(datos.getModulos()));
        }
        return rolRepository.save(rol);
    }

    @Transactional
    public void eliminar(Integer id) {
        if (!rolRepository.existsById(id)) {
            throw new ResourceNotFoundException("Rol no encontrado con id: " + id);
        }
        if (usuarioRepository.existsByRolIdRol(id)) {
            throw new IllegalStateException("No se puede eliminar el rol porque tiene usuarios asignados.");
        }
        rolRepository.deleteById(id);
    }

    /** Carga los módulos reales por id (el cliente puede enviar solo { idMod }). */
    private Set<Modulo> resolverModulos(Set<Modulo> modulos) {
        if (modulos == null || modulos.isEmpty()) {
            return new HashSet<>();
        }
        List<Integer> ids = modulos.stream().map(Modulo::getIdMod).filter(Objects::nonNull).toList();
        List<Modulo> encontrados = moduloRepository.findAllById(ids);
        if (encontrados.size() != new HashSet<>(ids).size()) {
            throw new IllegalArgumentException("Uno o más módulos seleccionados no existen.");
        }
        return new HashSet<>(encontrados);
    }

    private static void validar(Rol rol) {
        if (rol.getCodigo() == null || rol.getCodigo().isBlank()) {
            throw new IllegalArgumentException("El campo 'codigo' es obligatorio.");
        }
        if (rol.getDescripcion() == null || rol.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("El campo 'descripcion' es obligatorio.");
        }
    }
}
