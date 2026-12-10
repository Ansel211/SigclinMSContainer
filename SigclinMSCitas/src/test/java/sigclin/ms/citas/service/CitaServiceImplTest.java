package sigclin.ms.citas.service;

import feign.FeignException;
import org.junit.jupiter.api.Test;
import sigclin.ms.citas.client.MedicoClient;
import sigclin.ms.citas.client.PacienteClient;
import sigclin.ms.citas.dto.*;
import sigclin.ms.citas.dto.AgendaSemanalDTO.CitaBloqueDTO;
import sigclin.ms.citas.dto.AgendaSemanalDTO.TurnoDTO;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class CitaServiceImplTest {

    private static final LocalDate LUNES = LocalDate.of(2030, 1, 7);

    private final CitaRepository repo = mock(CitaRepository.class);
    private final PacienteClient pacienteClient = mock(PacienteClient.class);
    private final MedicoClient medicoClient = mock(MedicoClient.class);
    private final CitaServiceImpl service = new CitaServiceImpl(repo, pacienteClient, medicoClient, "America/Lima");

    private static HorarioMedicoDTO turno(int dia, String inicio, String fin) {
        HorarioMedicoDTO t = new HorarioMedicoDTO();
        t.setDiaSemana(dia);
        t.setHoraInicio(LocalTime.parse(inicio));
        t.setHoraFin(LocalTime.parse(fin));
        return t;
    }

    private static Cita cita(Long id, String hora, String estado) {
        return Cita.builder().id(id).medicoId(1L).pacienteId(1L).fecha(LUNES)
                .hora(LocalTime.parse(hora)).duracionMinutos(30).estado(estado).build();
    }

    private static PacienteDTO paciente() {
        PacienteDTO p = new PacienteDTO();
        p.setIdPaciente(1L);
        p.setNombres("Juan");
        p.setApellidoPaterno("Pérez");
        return p;
    }

    private static MedicoDTO medico() {
        MedicoDTO m = new MedicoDTO();
        m.setId(1L);
        m.setNombre("Dr. Carlos Mendoza");
        m.setEspecialidad("Cardiología");
        return m;
    }

    /** Mismo payload que envía citas.ts del frontend. */
    private static CitaRequestDTO solicitudFrontend(Long idPaciente, LocalDate fecha, String hora) {
        CitaRequestDTO dto = new CitaRequestDTO();
        CitaRequestDTO.PacienteRef p = new CitaRequestDTO.PacienteRef();
        p.setIdPaciente(idPaciente);
        CitaRequestDTO.MedicoRef m = new CitaRequestDTO.MedicoRef();
        m.setId(1L);
        dto.setPaciente(p);
        dto.setMedico(m);
        dto.setFecha(fecha);
        dto.setHora(LocalTime.parse(hora));
        dto.setDuracionMinutos(30);
        dto.setTipoConsulta("Control");
        return dto;
    }

    // ------------------------------------------------------------ cupos-libres

    @Test
    void cuposLibresExcluyeCrucesPeroNoCitasCanceladas() {
        when(medicoClient.findHorariosPorDia(1L, 1)).thenReturn(List.of(turno(1, "08:00", "10:00")));
        when(repo.findByMedicoIdAndFecha(1L, LUNES)).thenReturn(List.of(
                cita(1L, "08:30", "pendiente"),
                cita(2L, "09:00", "cancelada")));

        assertThat(service.obtenerCuposLibres(1L, LUNES, 30))
                .containsExactly("08:00", "09:00", "09:15", "09:30");
    }

    @Test
    void cuposLibresRecorreTodosLosTurnosDelDiaEnOrden() {
        when(medicoClient.findHorariosPorDia(1L, 1)).thenReturn(List.of(
                turno(1, "14:00", "15:00"),
                turno(1, "08:00", "09:00")));
        when(repo.findByMedicoIdAndFecha(1L, LUNES)).thenReturn(List.of());

        assertThat(service.obtenerCuposLibres(1L, LUNES, 60)).containsExactly("08:00", "14:00");
    }

    @Test
    void cuposLibresSinTurnoDevuelveListaVacia() {
        when(medicoClient.findHorariosPorDia(1L, 1)).thenReturn(List.of());
        assertThat(service.obtenerCuposLibres(1L, LUNES, 30)).isEmpty();
    }

    // ---------------------------------------------------------------- registrar

    @Test
    void registrarConPayloadDelFrontendGuardaLosCamposDelMonolito() {
        when(medicoClient.findById(1L)).thenReturn(medico());
        when(pacienteClient.findById(1L)).thenReturn(paciente());
        when(repo.findByMedicoIdAndFecha(1L, LUNES)).thenReturn(List.of());
        when(repo.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CitaResponseDTO r = service.registrar(solicitudFrontend(1L, LUNES, "08:45"));

        assertThat(r.getId()).isEqualTo(10L);
        assertThat(r.getNombrePaciente()).isEqualTo("Juan Pérez");
        assertThat(r.getEstado()).isEqualTo("pendiente");
        assertThat(r.getHora()).isEqualTo(LocalTime.of(8, 45));
        assertThat(r.getDuracionMinutos()).isEqualTo(30);
        assertThat(r.getTipoConsulta()).isEqualTo("Control");
        assertThat(r.getPaciente().getIdPaciente()).isEqualTo(1L);
        assertThat(r.getMedico().getEspecialidad()).isEqualTo("Cardiología");
    }

    @Test
    void registrarRechazaCruceDeHorario() {
        when(medicoClient.findById(1L)).thenReturn(medico());
        when(pacienteClient.findById(1L)).thenReturn(paciente());
        when(repo.findByMedicoIdAndFecha(1L, LUNES)).thenReturn(List.of(cita(1L, "08:30", "pendiente")));

        assertThatThrownBy(() -> service.registrar(solicitudFrontend(1L, LUNES, "08:45")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ocupado");
        verify(repo, never()).save(any());
    }

    @Test
    void registrarRechazaFechaPasada() {
        assertThatThrownBy(() -> service.registrar(solicitudFrontend(1L, LocalDate.of(2020, 1, 6), "09:00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("pasada");
    }

    @Test
    void registrarConPacienteInexistenteDevuelveMensajeClaro() {
        when(medicoClient.findById(1L)).thenReturn(medico());
        when(pacienteClient.findById(99L)).thenThrow(FeignException.NotFound.class);

        assertThatThrownBy(() -> service.registrar(solicitudFrontend(99L, LUNES, "09:00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El paciente seleccionado no existe.");
    }

    // ------------------------------------------------------- listado y agenda

    @Test
    void findAllAnidaPacienteYMedicoComoElMonolito() {
        when(repo.findAll()).thenReturn(List.of(cita(1L, "09:00", "pendiente")));
        when(pacienteClient.findAll()).thenReturn(List.of(paciente()));
        when(medicoClient.findAll()).thenReturn(List.of(medico()));

        CitaResponseDTO r = service.findAll().get(0);
        assertThat(r.getMedico().getEspecialidad()).isEqualTo("Cardiología");
        assertThat(r.getPaciente().getApellidoPaterno()).isEqualTo("Pérez");
    }

    @Test
    void findAllSiPacientesNoRespondeDevuelveLasCitasIgual() {
        when(repo.findAll()).thenReturn(List.of(cita(1L, "09:00", "pendiente")));
        when(pacienteClient.findAll()).thenThrow(FeignException.ServiceUnavailable.class);
        when(medicoClient.findAll()).thenReturn(List.of(medico()));

        CitaResponseDTO r = service.findAll().get(0);
        assertThat(r.getPaciente()).isNull();
        assertThat(r.getPacienteId()).isEqualTo(1L);
        assertThat(r.getMedico()).isNotNull();
    }

    @Test
    void agendaSemanalFormateaHorasYExcluyeCanceladas() {
        Cita activa = cita(1L, "09:00", "pendiente");
        activa.setNombrePaciente("Juan Pérez");
        when(medicoClient.findHorarios(1L)).thenReturn(List.of(turno(1, "08:00", "14:00")));
        when(repo.findByMedicoIdAndFechaBetween(1L, LUNES, LUNES.plusDays(6)))
                .thenReturn(List.of(activa, cita(2L, "10:00", "cancelada")));

        AgendaSemanalDTO agenda = service.obtenerAgendaSemanal(1L, LUNES, LUNES.plusDays(6));

        assertThat(agenda.turnos()).containsExactly(new TurnoDTO(1, "08:00", "14:00"));
        assertThat(agenda.citas()).containsExactly(
                new CitaBloqueDTO(1L, "2030-01-07", "09:00", 30, "Juan Pérez", "Consulta", "pendiente"));
        // El nombre ya está guardado en la cita: no hace falta consultar SigclinMSPacientes
        verifyNoInteractions(pacienteClient);
    }

    @Test
    void calendarioArmaTituloYNoDuplicaElTratamientoDelMedico() {
        Cita c = cita(1L, "09:00", "pendiente");
        c.setNombrePaciente("Juan Pérez");
        c.setTipoConsulta("Control");
        when(repo.findByMedicoIdAndFechaBetween(eq(1L), any(), any())).thenReturn(List.of(c));
        when(medicoClient.findAll()).thenReturn(List.of(medico()));

        CitaCalendarioDTO evento = service.obtenerCitasCalendario(1L, LUNES, LUNES).get(0);

        assertThat(evento.title()).isEqualTo("Cita: Juan Pérez (Control)");
        assertThat(evento.nombreMedico()).isEqualTo("Dr. Carlos Mendoza");
        assertThat(evento.start()).isEqualTo(LocalDateTime.of(2030, 1, 7, 9, 0));
        assertThat(evento.end()).isEqualTo(LocalDateTime.of(2030, 1, 7, 9, 30));
    }

    @Test
    void nCitasXMedicoResuelveNombresDesdeElServicioDeMedicos() {
        when(repo.contarCitasPorMedico()).thenReturn(List.of(
                new CitasPorMedicoDTO(1L, 3L), new CitasPorMedicoDTO(5L, 1L)));
        when(medicoClient.findAll()).thenReturn(List.of(medico()));

        assertThat(service.obtenerNCitasPorMedico()).containsExactly(
                new NCitasXMedicoDTO("Dr. Carlos Mendoza", 3L),
                new NCitasXMedicoDTO("Médico #5", 1L));
    }
}
