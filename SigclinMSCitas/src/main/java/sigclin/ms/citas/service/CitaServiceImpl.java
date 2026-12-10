package sigclin.ms.citas.service;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import sigclin.ms.citas.client.MedicoClient;
import sigclin.ms.citas.client.PacienteClient;
import sigclin.ms.citas.dto.*;
import sigclin.ms.citas.dto.AgendaSemanalDTO.CitaBloqueDTO;
import sigclin.ms.citas.dto.AgendaSemanalDTO.TurnoDTO;
import sigclin.ms.citas.exception.ResourceNotFoundException;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@Service
public class CitaServiceImpl implements CitaService {

    private static final Logger log = LoggerFactory.getLogger(CitaServiceImpl.class);

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final int DURACION_POR_DEFECTO = 30;
    private static final int PASO_CUPOS_MINUTOS = 15;
    private static final int MAX_CUPOS_POR_TURNO = 60;
    private static final String ESTADO_PENDIENTE = "pendiente";
    private static final String ESTADO_CANCELADA = "cancelada";

    private final CitaRepository citaRepository;
    private final PacienteClient pacienteClient;
    private final MedicoClient medicoClient;
    private final ZoneId zonaHoraria;

    public CitaServiceImpl(CitaRepository citaRepository,
                           PacienteClient pacienteClient,
                           MedicoClient medicoClient,
                           @Value("${app.zona-horaria:America/Lima}") String zonaHoraria) {
        this.citaRepository = citaRepository;
        this.pacienteClient = pacienteClient;
        this.medicoClient = medicoClient;
        // Los contenedores corren en UTC: "hoy" y "fecha pasada" se calculan con la hora local de la clínica
        this.zonaHoraria = ZoneId.of(zonaHoraria);
    }

    // ------------------------------------------------------------------ CRUD

    @Override
    public List<CitaResponseDTO> findAll() {
        List<Cita> citas = citaRepository.findAll();
        if (citas.isEmpty()) {
            return List.of();
        }
        Map<Long, PacienteDTO> pacientes = mapaPacientes();
        Map<Long, MedicoDTO> medicos = mapaMedicos();
        return citas.stream()
                .map(c -> CitaResponseDTO.from(c, pacientes.get(c.getPacienteId()), medicos.get(c.getMedicoId())))
                .toList();
    }

    @Override
    public CitaResponseDTO findById(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cita no encontrada con id: " + id));
        PacienteDTO paciente = cita.getPacienteId() == null ? null
                : intentar(() -> pacienteClient.findById(cita.getPacienteId()), "paciente " + cita.getPacienteId());
        MedicoDTO medico = cita.getMedicoId() == null ? null
                : intentar(() -> medicoClient.findById(cita.getMedicoId()), "médico " + cita.getMedicoId());
        return CitaResponseDTO.from(cita, paciente, medico);
    }

    /** Port de RegistrarCita del monolito (validaciones de fecha, existencia y cruce de horario). */
    @Override
    @Transactional
    public CitaResponseDTO registrar(CitaRequestDTO dto) {
        Long medicoId = dto.resolverMedicoId();
        if (medicoId == null) {
            throw new IllegalArgumentException("Debe seleccionar un médico válido.");
        }
        Long pacienteId = dto.resolverPacienteId();
        if (pacienteId == null) {
            throw new IllegalArgumentException("Debe seleccionar un paciente válido.");
        }
        if (dto.getFecha() == null || dto.getHora() == null) {
            throw new IllegalArgumentException("Debe indicar la fecha y la hora de la cita.");
        }
        if (LocalDateTime.of(dto.getFecha(), dto.getHora()).isBefore(LocalDateTime.now(zonaHoraria))) {
            throw new IllegalArgumentException("No se puede registrar una cita en una fecha u hora pasada.");
        }

        int duracion = dto.getDuracionMinutos() != null ? dto.getDuracionMinutos() : DURACION_POR_DEFECTO;
        if (duracion <= 0) {
            throw new IllegalArgumentException("La duración de la cita debe ser mayor a cero.");
        }
        LocalTime inicio = dto.getHora();
        LocalTime fin = inicio.plusMinutes(duracion);
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La cita no puede extenderse más allá de la medianoche.");
        }

        MedicoDTO medico = buscarMedico(medicoId);
        PacienteDTO paciente = buscarPaciente(pacienteId);

        for (Cita existente : citasActivasDelDia(medicoId, dto.getFecha())) {
            LocalTime inicioExistente = existente.getHora();
            LocalTime finExistente = inicioExistente.plusMinutes(duracionDe(existente));
            if (seCruzan(inicio, fin, inicioExistente, finExistente)) {
                throw new IllegalArgumentException("El médico ya se encuentra ocupado en este horario (Conflicto con cita de "
                        + inicioExistente + " a " + finExistente + ").");
            }
        }

        String nombrePaciente = paciente.nombreCorto();
        if (nombrePaciente.isBlank()) {
            nombrePaciente = dto.getNombrePaciente();
        }

        Cita cita = Cita.builder()
                .pacienteId(pacienteId)
                .medicoId(medicoId)
                .nombrePaciente(nombrePaciente)
                .fecha(dto.getFecha())
                .hora(inicio)
                .duracionMinutos(duracion)
                .tipoConsulta(dto.getTipoConsulta())
                .estado(ESTADO_PENDIENTE)
                .build();

        return CitaResponseDTO.from(citaRepository.save(cita), paciente, medico);
    }

    @Override
    public List<Cita> findByPacienteId(Long pacienteId) {
        return citaRepository.findAllByPacienteId(pacienteId);
    }

    // -------------------------------------------------------------- Reportes

    @Override
    public long totalCitasHoy() {
        return citaRepository.countByFecha(LocalDate.now(zonaHoraria));
    }

    @Override
    public List<NCitasXMedicoDTO> obtenerNCitasPorMedico() {
        List<CitasPorMedicoDTO> conteos = citaRepository.contarCitasPorMedico();
        if (conteos.isEmpty()) {
            return List.of();
        }
        Map<Long, MedicoDTO> medicos = mapaMedicos();
        return conteos.stream()
                .map(c -> {
                    MedicoDTO m = medicos.get(c.medicoId());
                    String nombre = (m != null && m.getNombre() != null) ? m.getNombre() : "Médico #" + c.medicoId();
                    return new NCitasXMedicoDTO(nombre, c.cantidad());
                })
                .toList();
    }

    @Override
    public List<CitasPorFechaDTO> obtenerCitasPorFecha() {
        return citaRepository.contarCitasPorFecha();
    }

    // ------------------------------------------------- Calendario y agenda

    @Override
    public List<CitaCalendarioDTO> obtenerCitasCalendario(Long idMedico, LocalDate fechaInicio, LocalDate fechaFin) {
        LocalDate hoy = LocalDate.now(zonaHoraria);
        LocalDate inicio = fechaInicio != null ? fechaInicio : hoy.minusMonths(1);
        LocalDate fin = fechaFin != null ? fechaFin : hoy.plusMonths(3);

        List<Cita> citas = (idMedico != null
                ? citaRepository.findByMedicoIdAndFechaBetween(idMedico, inicio, fin)
                : citaRepository.findByFechaBetween(inicio, fin))
                .stream()
                .filter(c -> c.getFecha() != null && c.getHora() != null)
                .toList();
        if (citas.isEmpty()) {
            return List.of();
        }

        Map<Long, MedicoDTO> medicos = mapaMedicos();
        Map<Long, PacienteDTO> pacientes = mapaPacientesSiFaltanNombres(citas);

        return citas.stream().map(c -> {
            LocalDateTime start = LocalDateTime.of(c.getFecha(), c.getHora());
            LocalDateTime end = start.plusMinutes(duracionDe(c));
            String nombrePaciente = nombrePaciente(c, pacientes.get(c.getPacienteId()), "Paciente sin nombre");
            MedicoDTO medico = medicos.get(c.getMedicoId());
            String nombreMedico = (medico != null && medico.getNombre() != null)
                    ? conTratamiento(medico.getNombre())
                    : "Médico General";
            String title = "Cita: " + nombrePaciente + " ("
                    + (c.getTipoConsulta() != null ? c.getTipoConsulta() : "General") + ")";
            return new CitaCalendarioDTO(c.getId(), title, start, end, c.getEstado(),
                    c.getMedicoId(), nombreMedico, nombrePaciente);
        }).toList();
    }

    /**
     * Port de obtenerCuposLibres del monolito: bloques cada 15 min dentro del turno
     * del médico que no se cruzan con citas existentes.
     * Diferencias: recorre todos los turnos del día (el monolito solo el primero)
     * y no cuenta las citas canceladas como ocupadas.
     */
    @Override
    public List<String> obtenerCuposLibres(Long idMedico, LocalDate fecha, int duracionMinutos) {
        if (duracionMinutos <= 0) {
            throw new IllegalArgumentException("La duración debe ser mayor a cero.");
        }
        int diaSemana = fecha.getDayOfWeek().getValue(); // 1=Lunes ... 7=Domingo
        List<HorarioMedicoDTO> turnos = llamar(() -> medicoClient.findHorariosPorDia(idMedico, diaSemana), "médicos");
        if (turnos == null || turnos.isEmpty()) {
            return List.of();
        }

        List<Cita> citasDelDia = citasActivasDelDia(idMedico, fecha);
        Set<String> cupos = new LinkedHashSet<>();

        turnos.stream()
                .filter(t -> t.getHoraInicio() != null && t.getHoraFin() != null)
                .sorted(Comparator.comparing(HorarioMedicoDTO::getHoraInicio))
                .forEach(turno -> {
                    LocalTime hora = turno.getHoraInicio();
                    for (int i = 0; i < MAX_CUPOS_POR_TURNO; i++) {
                        LocalTime inicioCupo = hora;
                        LocalTime finCupo = hora.plusMinutes(duracionMinutos);
                        if (finCupo.isAfter(turno.getHoraFin()) || !finCupo.isAfter(inicioCupo)) {
                            break;
                        }
                        boolean choca = citasDelDia.stream().anyMatch(c ->
                                seCruzan(inicioCupo, finCupo, c.getHora(), c.getHora().plusMinutes(duracionDe(c))));
                        if (!choca) {
                            cupos.add(inicioCupo.format(HH_MM));
                        }
                        hora = hora.plusMinutes(PASO_CUPOS_MINUTOS);
                        if (!hora.isAfter(inicioCupo)) {
                            break; // pasó la medianoche
                        }
                    }
                });
        return new ArrayList<>(cupos);
    }

    @Override
    public AgendaSemanalDTO obtenerAgendaSemanal(Long idMedico, LocalDate fechaInicio, LocalDate fechaFin) {
        List<HorarioMedicoDTO> horarios = llamar(() -> medicoClient.findHorarios(idMedico), "médicos");
        List<TurnoDTO> turnos = (horarios != null ? horarios : List.<HorarioMedicoDTO>of()).stream()
                .filter(h -> h.getHoraInicio() != null && h.getHoraFin() != null)
                .map(h -> new TurnoDTO(h.getDiaSemana(), h.getHoraInicio().format(HH_MM), h.getHoraFin().format(HH_MM)))
                .toList();

        List<Cita> citas = citaRepository.findByMedicoIdAndFechaBetween(idMedico, fechaInicio, fechaFin).stream()
                .filter(this::estaActiva)
                .filter(c -> c.getFecha() != null && c.getHora() != null)
                .toList();
        Map<Long, PacienteDTO> pacientes = mapaPacientesSiFaltanNombres(citas);

        List<CitaBloqueDTO> bloques = citas.stream()
                .map(c -> new CitaBloqueDTO(
                        c.getId(),
                        c.getFecha().toString(),
                        c.getHora().format(HH_MM),
                        duracionDe(c),
                        nombrePaciente(c, pacientes.get(c.getPacienteId()), "Paciente reservado"),
                        c.getTipoConsulta() != null ? c.getTipoConsulta() : "Consulta",
                        c.getEstado()))
                .toList();

        return new AgendaSemanalDTO(turnos, bloques);
    }

    // ------------------------------------------------------------- Helpers

    private List<Cita> citasActivasDelDia(Long medicoId, LocalDate fecha) {
        return citaRepository.findByMedicoIdAndFecha(medicoId, fecha).stream()
                .filter(this::estaActiva)
                .filter(c -> c.getHora() != null)
                .toList();
    }

    private boolean estaActiva(Cita c) {
        return c.getEstado() == null || !c.getEstado().equalsIgnoreCase(ESTADO_CANCELADA);
    }

    private static int duracionDe(Cita c) {
        return c.getDuracionMinutos() != null ? c.getDuracionMinutos() : DURACION_POR_DEFECTO;
    }

    private static boolean seCruzan(LocalTime inicioA, LocalTime finA, LocalTime inicioB, LocalTime finB) {
        return inicioA.isBefore(finB) && finA.isAfter(inicioB);
    }

    /** Usa el nombre guardado en la cita; si no hay, el del servicio de pacientes. */
    private static String nombrePaciente(Cita c, PacienteDTO paciente, String porDefecto) {
        if (c.getNombrePaciente() != null && !c.getNombrePaciente().isBlank()) {
            return c.getNombrePaciente().trim();
        }
        if (paciente != null && !paciente.nombreCorto().isBlank()) {
            return paciente.nombreCorto();
        }
        return porDefecto;
    }

    private static String conTratamiento(String nombreMedico) {
        return nombreMedico.startsWith("Dr") ? nombreMedico : "Dr. " + nombreMedico;
    }

    private MedicoDTO buscarMedico(Long id) {
        try {
            MedicoDTO medico = medicoClient.findById(id);
            if (medico == null) {
                throw new IllegalArgumentException("El médico seleccionado no existe.");
            }
            return medico;
        } catch (FeignException.NotFound e) {
            throw new IllegalArgumentException("El médico seleccionado no existe.");
        } catch (FeignException e) {
            throw servicioNoDisponible("médicos", e);
        }
    }

    private PacienteDTO buscarPaciente(Long id) {
        try {
            PacienteDTO paciente = pacienteClient.findById(id);
            if (paciente == null) {
                throw new IllegalArgumentException("El paciente seleccionado no existe.");
            }
            return paciente;
        } catch (FeignException.NotFound e) {
            throw new IllegalArgumentException("El paciente seleccionado no existe.");
        } catch (FeignException e) {
            throw servicioNoDisponible("pacientes", e);
        }
    }

    /** Para listados: si el otro servicio falla se devuelve la cita sin datos anidados. */
    private Map<Long, MedicoDTO> mapaMedicos() {
        List<MedicoDTO> medicos = intentar(medicoClient::findAll, "listado de médicos");
        return aMapa(medicos, MedicoDTO::getId);
    }

    private Map<Long, PacienteDTO> mapaPacientes() {
        List<PacienteDTO> pacientes = intentar(pacienteClient::findAll, "listado de pacientes");
        return aMapa(pacientes, PacienteDTO::getIdPaciente);
    }

    /** Solo consulta SigclinMSPacientes si alguna cita no tiene el nombre guardado. */
    private Map<Long, PacienteDTO> mapaPacientesSiFaltanNombres(List<Cita> citas) {
        boolean faltan = citas.stream()
                .anyMatch(c -> c.getNombrePaciente() == null || c.getNombrePaciente().isBlank());
        return faltan ? mapaPacientes() : new HashMap<>();
    }

    private static <T> Map<Long, T> aMapa(List<T> elementos, Function<T, Long> id) {
        if (elementos == null) {
            return new HashMap<>();
        }
        return elementos.stream()
                .filter(e -> e != null && id.apply(e) != null)
                .collect(Collectors.toMap(id, Function.identity(), (a, b) -> a, HashMap::new));
    }

    private <T> T intentar(Supplier<T> llamada, String descripcion) {
        try {
            return llamada.get();
        } catch (FeignException e) {
            log.warn("No se pudo obtener {}: {}", descripcion, e.getMessage());
            return null;
        }
    }

    private <T> T llamar(Supplier<T> llamada, String servicio) {
        try {
            return llamada.get();
        } catch (FeignException e) {
            throw servicioNoDisponible(servicio, e);
        }
    }

    private static ResponseStatusException servicioNoDisponible(String servicio, Exception causa) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo comunicar con el servicio de " + servicio + ".", causa);
    }
}
