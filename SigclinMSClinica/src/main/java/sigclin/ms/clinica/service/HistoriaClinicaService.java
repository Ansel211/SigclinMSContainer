package sigclin.ms.clinica.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sigclin.ms.clinica.auditoria.AuditoriaService;
import sigclin.ms.clinica.dto.HistoriaClinicaRequestDTO;
import sigclin.ms.clinica.dto.HistoriaClinicaResponseDTO;
import sigclin.ms.clinica.dto.MedicoDTO;
import sigclin.ms.clinica.dto.PacienteDTO;
import sigclin.ms.clinica.model.HistoriaClinica;
import sigclin.ms.clinica.repository.HistoriaClinicaRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class HistoriaClinicaService {

    static final String MODULO_AUDITORIA = "HISTORIA_CLINICA";

    private final HistoriaClinicaRepository repository;
    private final ReferenciaService referencias;
    private final AuditoriaService auditoria;
    private final ZoneId zonaHoraria;

    public HistoriaClinicaService(HistoriaClinicaRepository repository,
                                  ReferenciaService referencias,
                                  AuditoriaService auditoria,
                                  @Value("${app.zona-horaria:America/Lima}") String zonaHoraria) {
        this.repository = repository;
        this.referencias = referencias;
        this.auditoria = auditoria;
        this.zonaHoraria = ZoneId.of(zonaHoraria);
    }

    @Transactional(readOnly = true)
    public List<HistoriaClinicaResponseDTO> listarTodas() {
        List<HistoriaClinica> historias = repository.findAllByOrderByFechaAtencionDescIdDesc();
        if (historias.isEmpty()) {
            return List.of();
        }
        Map<Long, PacienteDTO> pacientes = referencias.pacientesPorId();
        Map<Long, MedicoDTO> medicos = referencias.medicosPorId();
        return historias.stream()
                .map(h -> HistoriaClinicaResponseDTO.from(h, pacientes.get(h.getPacienteId()), medicos.get(h.getMedicoId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoriaClinicaResponseDTO> listarPorPaciente(Long idPaciente) {
        List<HistoriaClinica> historias = repository.findByPacienteIdOrderByFechaAtencionDescIdDesc(idPaciente);
        if (historias.isEmpty()) {
            return List.of();
        }
        PacienteDTO paciente = referencias.pacienteSiDisponible(idPaciente);
        Map<Long, MedicoDTO> medicos = referencias.medicosPorId();
        return historias.stream()
                .map(h -> HistoriaClinicaResponseDTO.from(h, paciente, medicos.get(h.getMedicoId())))
                .toList();
    }

    @Transactional
    public HistoriaClinicaResponseDTO registrar(HistoriaClinicaRequestDTO request) {
        if (request == null) {
            throw new IllegalArgumentException("Debe enviar los datos de la consulta.");
        }
        Long pacienteId = request.resolverPacienteId();
        Long medicoId = request.resolverMedicoId();
        if (pacienteId == null) {
            throw new IllegalArgumentException("Debe seleccionar un paciente válido.");
        }
        if (medicoId == null) {
            throw new IllegalArgumentException("Debe seleccionar un médico válido.");
        }
        if (estaVacio(request.getAnamnesis())) {
            throw new IllegalArgumentException("La anamnesis es obligatoria.");
        }
        if (estaVacio(request.getDiagnostico())) {
            throw new IllegalArgumentException("El diagnóstico es obligatorio.");
        }

        PacienteDTO paciente = referencias.buscarPaciente(pacienteId);
        MedicoDTO medico = referencias.buscarMedico(medicoId);

        HistoriaClinica historia = new HistoriaClinica();
        historia.setPacienteId(pacienteId);
        historia.setMedicoId(medicoId);
        historia.setFechaAtencion(request.getFechaAtencion() != null
                ? request.getFechaAtencion()
                : LocalDate.now(zonaHoraria));
        historia.setAnamnesis(request.getAnamnesis().trim());
        historia.setDiagnostico(request.getDiagnostico().trim());
        historia.setTratamiento(request.getTratamiento());

        HistoriaClinica guardada = repository.saveAndFlush(historia);
        auditoria.registrarCreacion("public", "historia_clinica", guardada.getId().toString(), MODULO_AUDITORIA);
        return HistoriaClinicaResponseDTO.from(guardada, paciente, medico);
    }

    private static boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
