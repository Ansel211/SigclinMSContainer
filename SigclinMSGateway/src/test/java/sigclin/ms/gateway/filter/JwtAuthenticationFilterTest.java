package sigclin.ms.gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationFilterTest {

    private static final String SECRET = "clave-de-prueba-sigclin-con-al-menos-32-bytes";

    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(SECRET);

    /** Cadena que solo registra si el filtro dejó pasar la petición. */
    private static class CadenaCaptura implements GatewayFilterChain {
        ServerWebExchange exchange;

        @Override
        public Mono<Void> filter(ServerWebExchange exchange) {
            this.exchange = exchange;
            return Mono.empty();
        }
    }

    /** Firma igual que JwtUtil de SigclinMSAuth (claims compatibles con el frontend). */
    private static String token(String secret, long msHastaExpirar) {
        return token(secret, msHastaExpirar, Map.of("id", 7, "email", "admin@sigclin.com", "role", "ADMIN"));
    }

    private static String token(String secret, long msHastaExpirar, Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)
                .subject("admin@sigclin.com")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + msHastaExpirar))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private CadenaCaptura ejecutar(MockServerWebExchange exchange) {
        CadenaCaptura cadena = new CadenaCaptura();
        filter.filter(exchange, cadena).block();
        return cadena;
    }

    @Test
    void loginEsPublico() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/auth/login"));
        assertThat(ejecutar(exchange).exchange).isNotNull();
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void swaggerEsPublico() {
        for (String ruta : new String[]{"/v3/api-docs", "/swagger-ui/index.html", "/SIGCLINMSAUTH/v3/api-docs"}) {
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get(ruta));
            assertThat(ejecutar(exchange).exchange).as(ruta).isNotNull();
        }
    }

    @Test
    void sinTokenDevuelve401ConMensaje() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/cita/all"));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block())
                .contains("\"status\":401")
                .contains("\"message\":\"Se requiere un token JWT");
    }

    @Test
    void otrasRutasDeAuthRequierenToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/auth/usuarios"));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void rutasDeClinicaRequierenToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/clinica/recetas"));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenValidoPasaYPropagaIdentidad() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/paciente/all")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, 60_000)));
        CadenaCaptura cadena = ejecutar(exchange);

        assertThat(cadena.exchange).isNotNull();
        HttpHeaders reenviadas = cadena.exchange.getRequest().getHeaders();
        assertThat(reenviadas.getFirst("X-User-Id")).isEqualTo("7");
        assertThat(reenviadas.getFirst("X-User-Email")).isEqualTo("admin@sigclin.com");
        assertThat(reenviadas.getFirst("X-User-Rol")).isEqualTo("ADMIN");
    }

    @Test
    void tokensAnterioresConClaimRolSiguenPropagandoElRol() {
        String anterior = token(SECRET, 60_000, Map.of("id", 7, "email", "admin@sigclin.com", "rol", "MEDICO"));
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/paciente/all")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + anterior));

        assertThat(ejecutar(exchange).exchange.getRequest().getHeaders().getFirst("X-User-Rol")).isEqualTo("MEDICO");
    }

    @Test
    void reenviaLaIpRealDelClienteYDescartaLaQueEnviaElCliente() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/clinica/recetas")
                .remoteAddress(new InetSocketAddress("203.0.113.5", 51000))
                .header("X-Client-Ip", "1.1.1.1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, 60_000)));

        HttpHeaders reenviadas = ejecutar(exchange).exchange.getRequest().getHeaders();
        assertThat(reenviadas.get("X-Client-Ip")).containsExactly("203.0.113.5");
    }

    @Test
    void tokenFirmadoConOtraClaveEs401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/medico/all")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token("otra-clave-distinta-de-al-menos-32-bytes!!", 60_000)));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenExpiradoEs401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/medico/all")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(SECRET, -60_000)));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getBodyAsString().block()).contains("ha expirado");
    }

    @Test
    void clienteNoPuedeFalsificarCabecerasDeIdentidad() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/auth/login")
                .header("X-User-Id", "1").header("X-User-Rol", "ADMIN"));
        CadenaCaptura cadena = ejecutar(exchange);
        assertThat(cadena.exchange.getRequest().getHeaders().getFirst("X-User-Id")).isNull();
        assertThat(cadena.exchange.getRequest().getHeaders().getFirst("X-User-Rol")).isNull();
    }

    @Test
    void rutaPublicaConTraversalRequiereToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/SIGCLINMSCITAS/swagger-ui/../api/cita/all"));
        assertThat(ejecutar(exchange).exchange).isNull();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void preflightOptionsNoRequiereToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.options("/cita/all")
                .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"));
        assertThat(ejecutar(exchange).exchange).isNotNull();
    }
}
