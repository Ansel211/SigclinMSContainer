package sigclin.ms.clinica.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sigclin.ms.clinica.auditoria.AuditoriaService;
import sigclin.ms.clinica.dto.DetalleRecetaDTO;
import sigclin.ms.clinica.dto.MedicoDTO;
import sigclin.ms.clinica.dto.PacienteDTO;
import sigclin.ms.clinica.dto.RecetaRequestDTO;
import sigclin.ms.clinica.dto.RecetaResponseDTO;
import sigclin.ms.clinica.model.DetalleReceta;
import sigclin.ms.clinica.model.RecetaMedica;
import sigclin.ms.clinica.repository.RecetaMedicaRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class RecetaService {

    static final String MODULO_AUDITORIA = "RECETAS";

    private final RecetaMedicaRepository repository;
    private final ReferenciaService referencias;
    private final AuditoriaService auditoria;
    private final ZoneId zonaHoraria;

    public RecetaService(RecetaMedicaRepository repository,
                         ReferenciaService referencias,
                         AuditoriaService auditoria,
                         @Value("${app.zona-horaria:America/Lima}") String zonaHoraria) {
        this.repository = repository;
        this.referencias = referencias;
        this.auditoria = auditoria;
        this.zonaHoraria = ZoneId.of(zonaHoraria);
    }

    @Transactional(readOnly = true)
    public List<RecetaResponseDTO> listarTodas() {
        List<RecetaMedica> recetas = repository.findAllByOrderByFechaEmisionDescIdDesc();
        if (recetas.isEmpty()) {
            return List.of();
        }
        Map<Long, PacienteDTO> pacientes = referencias.pacientesPorId();
        Map<Long, MedicoDTO> medicos = referencias.medicosPorId();
        return recetas.stream()
                .map(r -> RecetaResponseDTO.from(r, pacientes.get(r.getPacienteId()), medicos.get(r.getMedicoId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RecetaResponseDTO> listarPorPaciente(Long idPaciente) {
        List<RecetaMedica> recetas = repository.findByPacienteIdOrderByFechaEmisionDescIdDesc(idPaciente);
        if (recetas.isEmpty()) {
            return List.of();
        }
        PacienteDTO paciente = referencias.pacienteSiDisponible(idPaciente);
        Map<Long, MedicoDTO> medicos = referencias.medicosPorId();
        return recetas.stream()
                .map(r -> RecetaResponseDTO.from(r, paciente, medicos.get(r.getMedicoId())))
                .toList();
    }

    @Transactional
    public RecetaResponseDTO emitir(RecetaRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("Debe enviar los datos de la receta.");
        }
        Long pacienteId = request.resolverPacienteId();
        Long medicoId = request.resolverMedicoId();
        if (pacienteId == null) {
            throw new IllegalArgumentException("Debe seleccionar un paciente válido.");
        }
        if (medicoId == null) {
            throw new IllegalArgumentException("Debe seleccionar un médico válido.");
        }
        if (estaVacio(request.getDiagnostico())) {
            throw new IllegalArgumentException("El diagnóstico es obligatorio.");
        }
        List<DetalleRecetaDTO> detalles = request.getDetalles() != null ? request.getDetalles() : List.of();
        if (detalles.isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un medicamento con dosis, frecuencia y duración.");
        }
        for (DetalleRecetaDTO d : detalles) {
            if (d == null || estaVacio(d.getMedicamento()) || estaVacio(d.getDosis())
                    || estaVacio(d.getFrecuencia()) || estaVacio(d.getDuracion())) {
                throw new IllegalArgumentException(
                        "Cada medicamento debe indicar nombre, dosis, frecuencia y duración.");
            }
        }

        PacienteDTO paciente = referencias.buscarPaciente(pacienteId);
        MedicoDTO medico = referencias.buscarMedico(medicoId);

        RecetaMedica receta = new RecetaMedica();
        receta.setPacienteId(pacienteId);
        receta.setMedicoId(medicoId);
        receta.setDiagnostico(request.getDiagnostico().trim());
        receta.setIndicacionesGenerales(request.getIndicacionesGenerales());
        receta.setFechaEmision(request.getFechaEmision() != null
                ? request.getFechaEmision()
                : LocalDate.now(zonaHoraria));
        receta.setFechaFirma(LocalDateTime.now(zonaHoraria));
        receta.setFirmada(true);
        receta.setCodigoValidacion(generarFirmaDigital(pacienteId, medicoId, receta.getDiagnostico()));
        detalles.forEach(d -> receta.agregarDetalle(aEntidad(d)));

        RecetaMedica guardada = repository.saveAndFlush(receta);
        auditoria.registrarCreacion("public", "receta_medica", guardada.getId().toString(), MODULO_AUDITORIA);
        return RecetaResponseDTO.from(guardada, paciente, medico);
    }

    /** Misma firma del monolito: SIGCLIN-REC-{año}-{12 primeros hex en mayúscula del SHA-256}. */
    String generarFirmaDigital(Long pacienteId, Long medicoId, String diagnostico) {
        try {
            String semilla = pacienteId + "-"
                    + medicoId + "-"
                    + diagnostico + "-"
                    + System.nanoTime();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(semilla.getBytes(StandardCharsets.UTF_8));
            String hex = HexFormat.of().formatHex(hash).substring(0, 12).toUpperCase();
            return "SIGCLIN-REC-" + LocalDate.now(zonaHoraria).getYear() + "-" + hex;
        } catch (Exception e) {
            return "SIGCLIN-REC-" + System.currentTimeMillis();
        }
    }

    private static DetalleReceta aEntidad(DetalleRecetaDTO dto) {
        DetalleReceta detalle = new DetalleReceta();
        detalle.setMedicamento(dto.getMedicamento().trim());
        detalle.setDosis(dto.getDosis().trim());
        detalle.setFrecuencia(dto.getFrecuencia().trim());
        detalle.setDuracion(dto.getDuracion().trim());
        detalle.setIndicaciones(dto.getIndicaciones());
        return detalle;
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
