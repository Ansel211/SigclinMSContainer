package sigclin.ms.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sigclin.ms.auth.dto.UsuarioRequestDTO;
import sigclin.ms.auth.exception.ResourceNotFoundException;
import sigclin.ms.auth.model.Persona;
import sigclin.ms.auth.model.Rol;
import sigclin.ms.auth.model.Usuario;
import sigclin.ms.auth.repository.PersonaRepository;
import sigclin.ms.auth.repository.RolRepository;
import sigclin.ms.auth.repository.UsuarioRepository;

import java.util.List;

/** Port de UsuarioServiceImpl del monolito (sin auditoría, que aún no está migrada). */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PersonaRepository personaRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll();
    }

    @Transactional
    public Usuario crearUsuario(UsuarioRequestDTO dto) {
        String email = requerido(dto.getEmail(), "email");
        String username = requerido(dto.getUsername(), "username");
        String numeroDocumento = requerido(dto.getNumeroDocumento(), "numeroDocumento");
        String password = requerido(dto.getPassword(), "password");

        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("El correo electrónico ya está registrado.");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("El nombre de usuario ya está registrado.");
        }
        if (personaRepository.existsByNumeroDocumento(numeroDocumento)) {
            throw new IllegalArgumentException("El número de documento ya está registrado.");
        }

        Rol rol = buscarRol(dto.getRolId());

        Persona persona = new Persona();
        persona.setNombre(requerido(dto.getNombre(), "nombre"));
        persona.setApellido(requerido(dto.getApellido(), "apellido"));
        persona.setNumeroDocumento(numeroDocumento);
        persona.setCorreo(email);
        Persona personaGuardada = personaRepository.saveAndFlush(persona);

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setEstado(dto.getEstado() != null ? dto.getEstado() : true);
        usuario.setPersona(personaGuardada);
        usuario.setRol(rol);
        return usuarioRepository.saveAndFlush(usuario);
    }

    @Transactional
    public Usuario actualizarUsuario(Long id, UsuarioRequestDTO dto) {
        Usuario usuario = buscarUsuario(id);
        Rol rol = buscarRol(dto.getRolId());
        String email = requerido(dto.getEmail(), "email");

        Persona persona = usuario.getPersona() != null ? usuario.getPersona() : new Persona();
        persona.setNombre(requerido(dto.getNombre(), "nombre"));
        persona.setApellido(requerido(dto.getApellido(), "apellido"));
        persona.setNumeroDocumento(requerido(dto.getNumeroDocumento(), "numeroDocumento"));
        persona.setCorreo(email);
        Persona personaGuardada = personaRepository.saveAndFlush(persona);

        usuario.setPersona(personaGuardada);
        usuario.setEmail(email);
        usuario.setUsername(requerido(dto.getUsername(), "username"));
        // La contraseña solo cambia si se envía una nueva
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        if (dto.getEstado() != null) {
            usuario.setEstado(dto.getEstado());
        }
        usuario.setRol(rol);
        return usuarioRepository.saveAndFlush(usuario);
    }

    /** Borrado lógico (estado = false), igual que en el monolito. */
    @Transactional
    public void eliminarUsuario(Long id) {
        Usuario usuario = buscarUsuario(id);
        usuario.setEstado(false);
        usuarioRepository.saveAndFlush(usuario);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }

    private Rol buscarRol(Integer rolId) {
        if (rolId == null) {
            throw new IllegalArgumentException("Debe seleccionar un rol.");
        }
        return rolRepository.findById(rolId)
                .orElseThrow(() -> new IllegalArgumentException("El rol seleccionado no existe."));
    }

    private static String requerido(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El campo '" + campo + "' es obligatorio.");
        }
        return valor.trim();
    }
}
