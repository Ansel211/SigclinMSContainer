package sigclin.ms.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Valida el JWT emitido por SigclinMSAuth en todas las rutas del Gateway,
 * excepto el login y la documentación Swagger/OpenAPI.
 * Si el token es válido, reenvía la identidad del usuario a los microservicios
 * en las cabeceras X-User-Id, X-User-Email y X-User-Rol. En todas las peticiones
 * envía además X-Client-Ip (IP del cliente, usada por la auditoría de SigclinMSClinica).
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final List<String> RUTAS_PUBLICAS = List.of(
            "/auth/login",
            // Swagger / OpenAPI, tanto en el Gateway como bajo el prefijo de cada servicio
            "/v3/api-docs", "/v3/api-docs/**", "/*/v3/api-docs", "/*/v3/api-docs/**",
            "/swagger-ui.html", "/*/swagger-ui.html",
            "/swagger-ui/**", "/*/swagger-ui/**",
            "/docs", "/docs/**", "/*/docs", "/*/docs/**",
            "/webjars/**", "/*/webjars/**"
    );

    /** Solo el Gateway las fija: siempre se descartan las que envíe el cliente. */
    private static final List<String> CABECERAS_DE_CONFIANZA =
            List.of("X-User-Id", "X-User-Email", "X-User-Rol", "X-Client-Ip");

    private final SecretKey key;
    private final List<PathPattern> patronesPublicos;

    public JwtAuthenticationFilter(@Value("${jwt.secret}") String secret) {
        // Misma derivación de clave que JwtUtil de SigclinMSAuth
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        PathPatternParser parser = new PathPatternParser();
        this.patronesPublicos = RUTAS_PUBLICAS.stream().map(parser::parse).toList();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // El cliente nunca puede fijar por sí mismo la identidad ni su IP
        ServerHttpRequest.Builder builder = request.mutate()
                .headers(h -> {
                    CABECERAS_DE_CONFIANZA.forEach(h::remove);
                    fijarSiExiste(h, "X-Client-Ip", ipDelCliente(request));
                });

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || esRutaPublica(request)) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return noAutorizado(exchange, "Se requiere un token JWT en la cabecera Authorization.");
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(authHeader.substring(7).trim())
                    .getPayload();

            builder.headers(h -> {
                fijarSiExiste(h, "X-User-Id", claims.get("id"));
                fijarSiExiste(h, "X-User-Email", claims.getSubject());
                // "role" es el claim que lee el frontend; "rol" lo usaban los tokens anteriores
                fijarSiExiste(h, "X-User-Rol", claims.get("role") != null ? claims.get("role") : claims.get("rol"));
            });
            return chain.filter(exchange.mutate().request(builder.build()).build());
        } catch (ExpiredJwtException e) {
            return noAutorizado(exchange, "El token JWT ha expirado.");
        } catch (JwtException | IllegalArgumentException e) {
            return noAutorizado(exchange, "El token JWT no es válido.");
        }
    }

    private boolean esRutaPublica(ServerHttpRequest request) {
        PathContainer path = request.getPath().pathWithinApplication();
        String raw = path.value();
        // Solo se aceptan como públicas rutas ya normalizadas: evita saltarse el filtro
        // con trucos como /swagger-ui/../api/... o segmentos codificados.
        if (raw.contains("..") || raw.contains("//") || raw.contains(";")
                || raw.contains("%") || raw.contains("\\")) {
            return false;
        }
        return patronesPublicos.stream().anyMatch(p -> p.matches(path));
    }

    /** Dirección TCP de quien se conecta al Gateway (no se confía en X-Forwarded-For del cliente). */
    private static String ipDelCliente(ServerHttpRequest request) {
        InetSocketAddress remota = request.getRemoteAddress();
        if (remota == null) {
            return null;
        }
        return remota.getAddress() != null ? remota.getAddress().getHostAddress() : remota.getHostString();
    }

    private static void fijarSiExiste(HttpHeaders headers, String nombre, Object valor) {
        if (valor != null) {
            headers.set(nombre, valor.toString());
        }
    }

    private Mono<Void> noAutorizado(ServerWebExchange exchange, String mensaje) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

        // Mismo formato que ErrorResponse de los microservicios
        String body = "{\"timestamp\":\"" + LocalDateTime.now() + "\","
                + "\"status\":401,"
                + "\"error\":\"Unauthorized\","
                + "\"message\":\"" + escaparJson(mensaje) + "\","
                + "\"path\":\"" + escaparJson(exchange.getRequest().getPath().value()) + "\"}";

        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private static String escaparJson(String valor) {
        StringBuilder sb = new StringBuilder(valor.length());
        for (char c : valor.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    @Override
    public int getOrder() {
        // Antes que RewritePath y el enrutamiento, para evaluar la ruta original
        return -100;
    }
}
