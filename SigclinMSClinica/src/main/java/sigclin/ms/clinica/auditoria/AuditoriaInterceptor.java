package sigclin.ms.clinica.auditoria;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Prepara el {@link AuditoriaContext} de cada petición a /api/**.
 * El usuario ya viene autenticado por el Gateway, que valida el JWT y reenvía
 * X-User-Id, X-User-Email y X-Client-Ip (el cliente no puede fijarlas: el Gateway las reemplaza).
 */
@Component
public class AuditoriaInterceptor implements HandlerInterceptor {

    public static final String CABECERA_USUARIO_ID = "X-User-Id";
    public static final String CABECERA_USUARIO_EMAIL = "X-User-Email";
    public static final String CABECERA_IP_CLIENTE = "X-Client-Ip";

    private static final Pattern IPV4 = Pattern.compile(
            "((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");
    private static final Pattern CARACTERES_IPV6 = Pattern.compile("[0-9A-Fa-f:.]+");

    private final String versionAplicacion;

    public AuditoriaInterceptor(@Value("${info.app.version:1.0.0}") String versionAplicacion) {
        this.versionAplicacion = versionAplicacion;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        AuditoriaContext.inicializar();
        AuditoriaContext.setIdUsuario(idUsuario(request.getHeader(CABECERA_USUARIO_ID)));
        AuditoriaContext.setEmailUsuario(recortar(request.getHeader(CABECERA_USUARIO_EMAIL), 255));

        // IP real del cliente según el Gateway; si no llega (p. ej. pruebas locales) la de la conexión
        String ip = normalizarIp(request.getHeader(CABECERA_IP_CLIENTE));
        AuditoriaContext.setIpOrigen(ip != null ? ip : normalizarIp(request.getRemoteAddr()));

        AuditoriaContext.setMetodoHttp(request.getMethod());
        AuditoriaContext.setEndpoint(recortar(request.getRequestURI(), 500));
        AuditoriaContext.setIdInteraccion(UUID.randomUUID());
        AuditoriaContext.setVersionAplicacion(versionAplicacion);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuditoriaContext.limpiar();
    }

    private static Long idUsuario(String cabecera) {
        if (cabecera == null || cabecera.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(cabecera.trim());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Devuelve la IP en formato canónico, o null si el valor no es una IP literal
     * (la columna ip_origen es de tipo inet y nunca se resuelve un nombre por DNS).
     */
    static String normalizarIp(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String ip = valor.trim();
        if (ip.startsWith("[") && ip.endsWith("]")) {
            ip = ip.substring(1, ip.length() - 1);
        }
        int zona = ip.indexOf('%');
        if (zona != -1) {
            ip = ip.substring(0, zona);
        }
        if (ip.regionMatches(true, 0, "::ffff:", 0, 7) && IPV4.matcher(ip.substring(7)).matches()) {
            return ip.substring(7);
        }
        if (IPV4.matcher(ip).matches()) {
            return ip;
        }
        if (ip.contains(":") && CARACTERES_IPV6.matcher(ip).matches()) {
            try {
                // Con ':' Java lo interpreta como literal IPv6, sin consultar DNS
                return InetAddress.getByName(ip).getHostAddress();
            } catch (UnknownHostException e) {
                return null;
            }
        }
        return null;
    }

    private static String recortar(String valor, int maximo) {
        if (valor == null) {
            return null;
        }
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }
}
