package sigclin.ms.clinica;

import com.jayway.jsonpath.JsonPath;
import feign.FeignException;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import sigclin.ms.clinica.auditoria.AuditoriaService;
import sigclin.ms.clinica.dto.MedicoDTO;
import sigclin.ms.clinica.dto.PacienteDTO;
import sigclin.ms.clinica.model.DetalleReceta;
import sigclin.ms.clinica.model.auditoria.Cambio;
import sigclin.ms.clinica.model.auditoria.Evento;
import sigclin.ms.clinica.repository.auditoria.CambioRepository;
import sigclin.ms.clinica.repository.auditoria.EventoRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClinicaApiTest extends ClinicaH2Test {

    private static final String RECETAS = "/api/clinica/recetas";
    private static final String HISTORIAS = "/api/clinica/historias-clinicas";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EventoRepository eventoRepository;

    @Autowired
    private CambioRepository cambioRepository;

    @Autowired
    private AuditoriaService auditoriaService;

    @BeforeEach
    void microserviciosSimulados() {
        PacienteDTO juan = paciente(1L, "Juan", "Pérez");
        PacienteDTO maria = paciente(2L, "María", "González");
        PacienteDTO pedro = paciente(3L, "Pedro", "Sánchez");
        MedicoDTO cardiologo = medico(1L, "Dr. Carlos Mendoza", "Cardiología");
        MedicoDTO general = medico(3L, "Dr. Luis Ramírez", "Medicina General");

        when(pacienteClient.findById(1L)).thenReturn(juan);
        when(pacienteClient.findById(2L)).thenReturn(maria);
        when(pacienteClient.findById(3L)).thenReturn(pedro);
        when(pacienteClient.findById(99L)).thenThrow(FeignException.NotFound.class);
        when(pacienteClient.findAll()).thenReturn(List.of(juan, maria, pedro));
        when(medicoClient.findById(1L)).thenReturn(cardiologo);
        when(medicoClient.findById(3L)).thenReturn(general);
        when(medicoClient.findAll()).thenReturn(List.of(cardiologo, general));
    }

    @Test
    void sinLaCabeceraDelGatewayEsRechazada() throws Exception {
        mvc.perform(get(RECETAS)).andExpect(status().isForbidden());
    }

    @Test
    void emiteLaRecetaFirmadaYAuditaConLasCabecerasDelGateway() throws Exception {
        String cuerpo = """
                {"fechaEmision": "2026-12-10", "diagnostico": "Bronquitis aguda", "indicacionesGenerales": "Reposo",
                 "paciente": {"idPaciente": 1}, "medico": {"id": 3},
                 "detalles": [
                   {"medicamento": "Ambroxol 30 mg", "dosis": "1 tableta", "frecuencia": "Cada 8 horas", "duracion": "5 días", "indicaciones": ""},
                   {"medicamento": "Paracetamol 500 mg", "dosis": "1 tableta", "frecuencia": "Cada 8 horas", "duracion": "3 días"}
                 ]}
                """;

        String respuesta = mvc.perform(post(RECETAS)
                        .header("X-Gateway-Request", "true")
                        .header("X-User-Id", "7")
                        .header("X-User-Email", "medico@sigclin.com")
                        .header("X-Client-Ip", "203.0.113.9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoValidacion").value(matchesPattern("SIGCLIN-REC-\\d{4}-[0-9A-F]{12}")))
                .andExpect(jsonPath("$.firmada").value(true))
                .andExpect(jsonPath("$.fechaEmision").value("2026-12-10"))
                .andExpect(jsonPath("$.fechaFirma").isNotEmpty())
                .andExpect(jsonPath("$.paciente.nombres").value("Juan"))
                .andExpect(jsonPath("$.medico.especialidad").value("Medicina General"))
                .andExpect(jsonPath("$.detalles.length()").value(2))
                .andExpect(jsonPath("$.detalles[0].id").isNumber())
                .andExpect(jsonPath("$.detalles[0].medicamento").value("Ambroxol 30 mg"))
                .andReturn().getResponse().getContentAsString();

        // La secuencia continúa después de los datos iniciales (setval del script)
        long id = ((Number) JsonPath.read(respuesta, "$.id")).longValue();
        assertThat(id).isGreaterThan(2L);

        Evento evento = evento("receta_medica", String.valueOf(id), "INSERT");
        assertThat(evento.getNombreEsquema()).isEqualTo("public");
        assertThat(evento.getModulo()).isEqualTo("RECETAS");
        assertThat(evento.getIdUsuario()).isEqualTo(7L);
        assertThat(evento.getEmailUsuario()).isEqualTo("medico@sigclin.com");
        assertThat(evento.getIpOrigen()).isEqualTo("203.0.113.9");
        assertThat(evento.getMetodoHttp()).isEqualTo("POST");
        assertThat(evento.getEndpoint()).isEqualTo(RECETAS);
        assertThat(evento.getCodigoHttp()).isEqualTo(201);
        assertThat(evento.getResultado()).isEqualTo("SUCCESS");
        assertThat(evento.getIdInteraccion()).isNotNull();
        assertThat(evento.getVersionAplicacion()).isEqualTo("1.0.0");
        assertThat(evento.getFechaEvento()).isNotNull();
    }

    @Test
    void pacienteInexistenteDevuelve400ConMensajeJsonYNoAudita() throws Exception {
        long eventosAntes = eventoRepository.count();

        mvc.perform(post(RECETAS)
                        .header("X-Gateway-Request", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diagnostico": "Gripe", "paciente": {"idPaciente": 99}, "medico": {"id": 3},
                                 "detalles": [{"medicamento": "Paracetamol", "dosis": "1", "frecuencia": "c/8h", "duracion": "3 días"}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("El paciente seleccionado no existe."))
                .andExpect(jsonPath("$.path").value(RECETAS));

        assertThat(eventoRepository.count()).isEqualTo(eventosAntes);
    }

    @Test
    void recetaSinMedicamentosDevuelve400() throws Exception {
        mvc.perform(post(RECETAS)
                        .header("X-Gateway-Request", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diagnostico": "Gripe", "paciente": {"idPaciente": 1}, "medico": {"id": 3}, "detalles": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Agregue al menos un medicamento con dosis, frecuencia y duración."));
    }

    @Test
    void listaLasRecetasDelPacienteConDetallesYMedico() throws Exception {
        mvc.perform(get(RECETAS + "/paciente/3").header("X-Gateway-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].codigoValidacion").value("SIGCLIN-REC-2026-E0C46FAD05EB"))
                .andExpect(jsonPath("$[0].paciente.nombres").value("Pedro"))
                .andExpect(jsonPath("$[0].medico.especialidad").value("Cardiología"))
                .andExpect(jsonPath("$[0].detalles[0].medicamento").value("Losartán 50 mg"));
    }

    @Test
    void elListadoRespondeAunqueMedicosNoEsteDisponible() throws Exception {
        when(medicoClient.findAll()).thenThrow(FeignException.ServiceUnavailable.class);

        String json = mvc.perform(get(RECETAS).header("X-Gateway-Request", "true"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<Map<String, Object>> recetas = JsonPath.read(json, "$");
        Map<String, Object> receta = recetas.stream()
                .filter(r -> ((Number) r.get("id")).longValue() == 2L)
                .findFirst().orElseThrow();
        assertThat(receta.get("medico")).isNull();
        assertThat(((Number) receta.get("medicoId")).longValue()).isEqualTo(1L);
        assertThat(receta.get("paciente")).asInstanceOf(InstanceOfAssertFactories.MAP)
                .containsEntry("nombres", "Pedro");
    }

    @Test
    void registraLaHistoriaClinicaYLaAudita() throws Exception {
        String respuesta = mvc.perform(post(HISTORIAS)
                        .header("X-Gateway-Request", "true")
                        .header("X-User-Id", "5")
                        .header("X-User-Email", "admin@sigclin.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fechaAtencion": "2026-12-10", "anamnesis": "Tos seca de 3 días", "diagnostico": "Resfriado común",
                                 "tratamiento": "Hidratación", "paciente": {"idPaciente": 2}, "medico": {"id": 3}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fechaAtencion").value("2026-12-10"))
                .andExpect(jsonPath("$.paciente.nombres").value("María"))
                .andExpect(jsonPath("$.medico.nombre").value("Dr. Luis Ramírez"))
                .andReturn().getResponse().getContentAsString();

        long id = ((Number) JsonPath.read(respuesta, "$.id")).longValue();
        assertThat(id).isGreaterThan(3L);
        Evento evento = evento("historia_clinica", String.valueOf(id), "INSERT");
        assertThat(evento.getModulo()).isEqualTo("HISTORIA_CLINICA");
        assertThat(evento.getIdUsuario()).isEqualTo(5L);
        assertThat(evento.getEmailUsuario()).isEqualTo("admin@sigclin.com");
        // Sin X-Client-Ip se usa la IP de la conexión (MockMvc: 127.0.0.1)
        assertThat(evento.getIpOrigen()).isEqualTo("127.0.0.1");
    }

    @Test
    void historiaSinAnamnesisDevuelve400() throws Exception {
        mvc.perform(post(HISTORIAS)
                        .header("X-Gateway-Request", "true")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diagnostico": "Resfriado común", "paciente": {"idPaciente": 2}, "medico": {"id": 3}}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La anamnesis es obligatoria."));
    }

    @Test
    void listaLaHistoriaDelPaciente() throws Exception {
        mvc.perform(get(HISTORIAS + "/paciente/3").header("X-Gateway-Request", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].diagnostico").value("Hipertensión arterial esencial"))
                .andExpect(jsonPath("$[0].medico.nombre").value("Dr. Carlos Mendoza"));
    }

    @Test
    void actualizacionYEliminacionGuardanLosCambiosCampoPorCampo() {
        DetalleReceta antes = detalle("1 tableta");
        DetalleReceta despues = detalle("2 tabletas");

        auditoriaService.registrarActualizacion("public", "detalle_receta", "900", "RECETAS", antes, despues);
        List<Cambio> cambiosUpdate = cambioRepository.findByEventoIdEvento(
                evento("detalle_receta", "900", "UPDATE").getIdEvento());
        assertThat(cambiosUpdate).singleElement().satisfies(c -> {
            assertThat(c.getNombreCampo()).isEqualTo("dosis");
            assertThat(c.getValorAnterior()).isEqualTo("1 tableta");
            assertThat(c.getValorNuevo()).isEqualTo("2 tabletas");
        });

        auditoriaService.registrarEliminacion("public", "detalle_receta", "900", "RECETAS", despues);
        Evento eliminacion = evento("detalle_receta", "900", "DELETE");
        // Fuera de una petición HTTP no hay usuario: se registra 0, como en el monolito
        assertThat(eliminacion.getIdUsuario()).isZero();
        assertThat(eliminacion.getCodigoHttp()).isEqualTo(204);
        assertThat(cambioRepository.findByEventoIdEvento(eliminacion.getIdEvento()))
                .allSatisfy(c -> assertThat(c.getValorNuevo()).isNull())
                .extracting(Cambio::getNombreCampo, Cambio::getValorAnterior)
                .contains(tuple("medicamento", "Losartán 50 mg"), tuple("dosis", "2 tabletas"));
    }

    private Evento evento(String tabla, String idRegistro, String operacion) {
        return eventoRepository.findAll().stream()
                .filter(e -> tabla.equals(e.getNombreTabla())
                        && idRegistro.equals(e.getIdRegistro())
                        && operacion.equals(e.getOperacion()))
                .max(Comparator.comparing(Evento::getIdEvento))
                .orElseThrow(() -> new AssertionError("No se registró " + operacion + " de " + tabla + " " + idRegistro));
    }

    private static DetalleReceta detalle(String dosis) {
        DetalleReceta d = new DetalleReceta();
        d.setId(900L);
        d.setMedicamento("Losartán 50 mg");
        d.setDosis(dosis);
        d.setFrecuencia("Cada 24 horas");
        d.setDuracion("30 días");
        return d;
    }

    private static PacienteDTO paciente(Long id, String nombres, String apellidoPaterno) {
        PacienteDTO p = new PacienteDTO();
        p.setIdPaciente(id);
        p.setNombres(nombres);
        p.setApellidoPaterno(apellidoPaterno);
        return p;
    }

    private static MedicoDTO medico(Long id, String nombre, String especialidad) {
        MedicoDTO m = new MedicoDTO();
        m.setId(id);
        m.setNombre(nombre);
        m.setEspecialidad(especialidad);
        return m;
    }
}
