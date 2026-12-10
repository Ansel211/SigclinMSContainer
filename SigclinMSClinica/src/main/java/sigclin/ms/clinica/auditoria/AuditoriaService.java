package sigclin.ms.clinica.auditoria;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sigclin.ms.clinica.model.auditoria.Cambio;
import sigclin.ms.clinica.model.auditoria.Evento;
import sigclin.ms.clinica.repository.auditoria.CambioRepository;
import sigclin.ms.clinica.repository.auditoria.EventoRepository;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registro de auditoría migrado del monolito (esquema auditoria, tablas evento y cambio).
 * Cada registro va en su propia transacción, como en el monolito.
 */
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

    private final EventoRepository eventoRepository;
    private final CambioRepository cambioRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarCreacion(String esquema, String tabla, String idRegistro, String modulo) {
        eventoRepository.save(construirEvento(esquema, tabla, idRegistro, modulo, "INSERT", HttpStatus.CREATED));
        log.debug("[Auditoria] INSERT registrado -> tabla={}.{} id={}", esquema, tabla, idRegistro);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarActualizacion(String esquema, String tabla, String idRegistro, String modulo,
                                       Object estadoAnterior, Object estadoNuevo) {
        Evento evento = eventoRepository.save(
                construirEvento(esquema, tabla, idRegistro, modulo, "UPDATE", HttpStatus.OK));
        List<Cambio> cambios = compararCampos(evento, estadoAnterior, estadoNuevo);
        if (!cambios.isEmpty()) {
            cambioRepository.saveAll(cambios);
        }
        log.debug("[Auditoria] UPDATE registrado -> tabla={}.{} id={} cambios={}", esquema, tabla, idRegistro, cambios.size());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarEliminacion(String esquema, String tabla, String idRegistro, String modulo,
                                     Object estadoAnterior) {
        Evento evento = eventoRepository.save(
                construirEvento(esquema, tabla, idRegistro, modulo, "DELETE", HttpStatus.NO_CONTENT));
        List<Cambio> cambios = capturarEstado(evento, estadoAnterior);
        if (!cambios.isEmpty()) {
            cambioRepository.saveAll(cambios);
        }
        log.debug("[Auditoria] DELETE registrado -> tabla={}.{} id={} campos={}", esquema, tabla, idRegistro, cambios.size());
    }

    /**
     * El código HTTP es el que devuelven los controladores cuando la operación termina bien
     * (en este punto la respuesta aún no tiene su estado final).
     */
    private Evento construirEvento(String esquema, String tabla, String idRegistro, String modulo,
                                   String operacion, HttpStatus codigoExito) {
        return Evento.builder()
                .nombreEsquema(esquema)
                .nombreTabla(tabla)
                .idRegistro(idRegistro)
                .modulo(modulo)
                .operacion(operacion)
                .fechaEvento(OffsetDateTime.now())
                .resultado("SUCCESS")
                .idUsuario(AuditoriaContext.getIdUsuario())
                .emailUsuario(AuditoriaContext.getEmailUsuario())
                .ipOrigen(AuditoriaContext.getIpOrigen())
                .metodoHttp(AuditoriaContext.getMetodoHttp())
                .endpoint(AuditoriaContext.getEndpoint())
                .codigoHttp(codigoExito.value())
                .idInteraccion(AuditoriaContext.getIdInteraccion())
                .versionAplicacion(AuditoriaContext.getVersionAplicacion())
                .build();
    }

    private List<Cambio> compararCampos(Evento evento, Object anterior, Object nuevo) {
        List<Cambio> cambios = new ArrayList<>();
        if (anterior == null || nuevo == null) {
            return cambios;
        }
        for (Field campo : camposAuditables(anterior.getClass())) {
            try {
                Object va = campo.get(anterior);
                Object vn = campo.get(nuevo);
                if (!Objects.equals(va, vn)) {
                    cambios.add(cambio(evento, campo.getName(), aTexto(va), aTexto(vn)));
                }
            } catch (IllegalAccessException | IllegalArgumentException e) {
                log.warn("[Auditoria] No se pudo leer el campo '{}': {}", campo.getName(), e.getMessage());
            }
        }
        return cambios;
    }

    private List<Cambio> capturarEstado(Evento evento, Object objeto) {
        List<Cambio> cambios = new ArrayList<>();
        if (objeto == null) {
            return cambios;
        }
        for (Field campo : camposAuditables(objeto.getClass())) {
            try {
                cambios.add(cambio(evento, campo.getName(), aTexto(campo.get(objeto)), null));
            } catch (IllegalAccessException e) {
                log.warn("[Auditoria] No se pudo leer el campo '{}': {}", campo.getName(), e.getMessage());
            }
        }
        return cambios;
    }

    /**
     * Campos propios del objeto (y de sus superclases), sin estáticos, contraseñas ni colecciones
     * (una colección perezosa de JPA no se puede leer fuera de su sesión).
     */
    private static List<Field> camposAuditables(Class<?> tipo) {
        List<Field> campos = new ArrayList<>();
        for (Class<?> c = tipo; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field campo : c.getDeclaredFields()) {
                if (Modifier.isStatic(campo.getModifiers())
                        || "password".equalsIgnoreCase(campo.getName())
                        || Collection.class.isAssignableFrom(campo.getType())
                        || Map.class.isAssignableFrom(campo.getType())) {
                    continue;
                }
                campo.setAccessible(true);
                campos.add(campo);
            }
        }
        return campos;
    }

    private static Cambio cambio(Evento evento, String campo, String anterior, String nuevo) {
        return Cambio.builder()
                .evento(evento)
                .nombreCampo(campo)
                .valorAnterior(anterior)
                .valorNuevo(nuevo)
                .build();
    }

    private static String aTexto(Object valor) {
        return valor == null ? null : valor.toString();
    }
}
