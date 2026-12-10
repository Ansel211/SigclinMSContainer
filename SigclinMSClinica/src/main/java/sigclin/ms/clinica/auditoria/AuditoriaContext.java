package sigclin.ms.clinica.auditoria;

import java.util.UUID;

/**
 * Datos de la petición en curso que se guardan en auditoria.evento.
 * Lo llena {@link AuditoriaInterceptor} con las cabeceras que envía el Gateway.
 */
public final class AuditoriaContext {

    private static final ThreadLocal<AuditoriaContext> HOLDER = new ThreadLocal<>();

    private Long idUsuario;
    private String emailUsuario;
    private String ipOrigen;
    private String metodoHttp;
    private String endpoint;
    private UUID idInteraccion;
    private String versionAplicacion;

    private AuditoriaContext() {
    }

    public static void inicializar() {
        HOLDER.set(new AuditoriaContext());
    }

    public static void limpiar() {
        HOLDER.remove();
    }

    public static Long getIdUsuario() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null && ctx.idUsuario != null ? ctx.idUsuario : 0L;
    }

    public static String getEmailUsuario() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.emailUsuario : null;
    }

    public static String getIpOrigen() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.ipOrigen : null;
    }

    public static String getMetodoHttp() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.metodoHttp : null;
    }

    public static String getEndpoint() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.endpoint : null;
    }

    public static UUID getIdInteraccion() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.idInteraccion : null;
    }

    public static String getVersionAplicacion() {
        AuditoriaContext ctx = HOLDER.get();
        return ctx != null ? ctx.versionAplicacion : null;
    }

    public static void setIdUsuario(Long idUsuario) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.idUsuario = idUsuario;
    }

    public static void setEmailUsuario(String emailUsuario) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.emailUsuario = emailUsuario;
    }

    public static void setIpOrigen(String ipOrigen) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.ipOrigen = ipOrigen;
    }

    public static void setMetodoHttp(String metodoHttp) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.metodoHttp = metodoHttp;
    }

    public static void setEndpoint(String endpoint) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.endpoint = endpoint;
    }

    public static void setIdInteraccion(UUID idInteraccion) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.idInteraccion = idInteraccion;
    }

    public static void setVersionAplicacion(String versionAplicacion) {
        AuditoriaContext ctx = HOLDER.get();
        if (ctx != null) ctx.versionAplicacion = versionAplicacion;
    }
}
