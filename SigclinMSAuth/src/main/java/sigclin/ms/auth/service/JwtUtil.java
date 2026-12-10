package sigclin.ms.auth.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import sigclin.ms.auth.model.Modulo;
import sigclin.ms.auth.model.Persona;
import sigclin.ms.auth.model.Usuario;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration:86400000}")
    private long expiration;

    public String generateToken(Usuario usuario, List<Modulo> modulos) {
        Map<String, Object> claims = new HashMap<>();
        // Mismos claims que el monolito: el frontend (SessionService) lee personaId, names, email, role y modules
        if (usuario.getPersona() != null) {
            claims.put("personaId", usuario.getPersona().getId());
            claims.put("names", nombreCompleto(usuario.getPersona()));
        }
        claims.put("email", usuario.getEmail());
        if (usuario.getRol() != null) {
            claims.put("role", usuario.getRol().getCodigo());
        }
        claims.put("modules", modulos);
        // El Gateway reenvía "id" como X-User-Id (auditoría en los microservicios)
        claims.put("id", usuario.getId());
        claims.put("username", usuario.getUsername());

        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        return Jwts.builder()
                .claims(claims)
                .subject(usuario.getEmail())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key)
                .compact();
    }

    private static String nombreCompleto(Persona persona) {
        String nombre = persona.getNombre() != null ? persona.getNombre() : "";
        String apellido = persona.getApellido() != null ? persona.getApellido() : "";
        return (nombre + " " + apellido).trim();
    }
}