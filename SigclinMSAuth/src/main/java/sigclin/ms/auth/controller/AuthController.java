package sigclin.ms.auth.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sigclin.ms.auth.dto.AuthRequestDTO;
import sigclin.ms.auth.dto.AuthResponseDTO;
import sigclin.ms.auth.service.AuthService;

/** Vía Gateway: /auth/login (ruta pública). Usuarios, roles y módulos están en sus propios controladores. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody AuthRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
