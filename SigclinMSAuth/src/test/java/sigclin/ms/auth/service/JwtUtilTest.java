package sigclin.ms.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import sigclin.ms.auth.model.Modulo;
import sigclin.ms.auth.model.Persona;
import sigclin.ms.auth.model.Rol;
import sigclin.ms.auth.model.Usuario;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "clave-de-prueba-sigclin-con-al-menos-32-bytes";

    private final JwtUtil jwtUtil = new JwtUtil();

    private Claims generarYLeer(Usuario usuario, List<Modulo> modulos) {
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 60_000L);
        String token = jwtUtil.generateToken(usuario, modulos);
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @Test
    void incluyeLosClaimsQueLeenElFrontendYElGateway() {
        Persona persona = new Persona();
        persona.setId(4L);
        persona.setNombre("Ana");
        persona.setApellido("Torres");
        Rol rol = new Rol();
        rol.setCodigo("MEDICO");
        Usuario usuario = new Usuario();
        usuario.setId(9L);
        usuario.setEmail("ana@sigclin.com");
        usuario.setUsername("atorres");
        usuario.setPersona(persona);
        usuario.setRol(rol);

        Claims claims = generarYLeer(usuario,
                List.of(new Modulo(4, "Gestión de Citas", "/principal/citas", true, 4)));

        // SessionService del frontend: email, personaId, names, role, modules
        assertThat(claims.getSubject()).isEqualTo("ana@sigclin.com");
        assertThat(claims.get("email")).isEqualTo("ana@sigclin.com");
        assertThat(((Number) claims.get("personaId")).longValue()).isEqualTo(4L);
        assertThat(claims.get("names")).isEqualTo("Ana Torres");
        assertThat(claims.get("role")).isEqualTo("MEDICO");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> modulos = claims.get("modules", List.class);
        assertThat(modulos).singleElement().satisfies(m -> {
            assertThat(m.get("url")).isEqualTo("/principal/citas");
            assertThat(m.get("descripcion")).isEqualTo("Gestión de Citas");
        });
        // Gateway: X-User-Id
        assertThat(((Number) claims.get("id")).longValue()).isEqualTo(9L);
        assertThat(claims).doesNotContainKeys("rol", "modulos");
    }

    @Test
    void usuarioSinPersonaNiRolNoRompeElToken() {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setEmail("admin@sigclin.com");
        usuario.setUsername("admin");

        Claims claims = generarYLeer(usuario, List.of());

        assertThat(claims).doesNotContainKeys("personaId", "names", "role");
        assertThat(claims.get("email")).isEqualTo("admin@sigclin.com");
        assertThat(claims.get("modules", List.class)).isEmpty();
    }
}
