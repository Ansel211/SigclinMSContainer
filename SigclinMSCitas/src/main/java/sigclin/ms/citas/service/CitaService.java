package sigclin.ms.citas.service;

import sigclin.ms.citas.dto.*;
import sigclin.ms.citas.model.Cita;

import java.time.LocalDate;
import java.util.List;

public interface CitaService {

    List<CitaResponseDTO> findAll();

    CitaResponseDTO findById(Long id);

    CitaResponseDTO registrar(CitaRequestDTO dto);

    /** Usado por SigclinMSPacientes vía OpenFeign. */
    List<Cita> findByPacienteId(Long pacienteId);

    long totalCitasHoy();

    List<NCitasXMedicoDTO> obtenerNCitasPorMedico();

    List<CitasPorFechaDTO> obtenerCitasPorFecha();

    List<CitaCalendarioDTO> obtenerCitasCalendario(Long idMedico, LocalDate fechaInicio, LocalDate fechaFin);

    List<String> obtenerCuposLibres(Long idMedico, LocalDate fecha, int duracionMinutos);

    AgendaSemanalDTO obtenerAgendaSemanal(Long idMedico, LocalDate fechaInicio, LocalDate fechaFin);
}
