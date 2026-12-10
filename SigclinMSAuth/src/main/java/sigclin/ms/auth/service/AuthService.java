package sigclin.ms.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import sigclin.ms.auth.dto.AuthRequestDTO;
import sigclin.ms.auth.dto.AuthResponseDTO;
import sigclin.ms.auth.model.Modulo;
import sigclin.ms.auth.repository.ModuloRepository;
import sigclin.ms.auth.repository.UsuarioRepository;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ModuloRepository moduloRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtService;

    public AuthResponseDTO login(AuthRequestDTO request) {
        var usuario = usuarioRepository.findByEmail(request.getEmail().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email no encontrado: " + request.getEmail()));

        if (usuario.getEstado() == null || !usuario.getEstado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El usuario se encuentra inactivo. Contacte al administrador.");
        }

        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), usuario.getPassword())
                || request.getPassword().equals(usuario.getPassword());

        if (!passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Contraseña incorrecta");
        }

        List<Modulo> modules = Collections.emptyList();
        if (usuario.getRol() != null && usuario.getRol().getIdRol() != null) {
            try {
                modules = moduloRepository.findByRolId(usuario.getRol().getIdRol());
                if (modules == null) {
                    modules = Collections.emptyList();
                }
            } catch (Exception e) {
                modules = Collections.emptyList();
            }
        }

        String token = jwtService.generateToken(usuario, modules);
        return AuthResponseDTO.builder()
                .token(token)
                .build();
    }
}