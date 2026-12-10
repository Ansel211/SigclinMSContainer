package sigclin.ms.citas.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sigclin.ms.citas.dto.*;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.service.CitaService;

import java.time.LocalDate;
import java.util.List;

/** Vía Gateway: /cita/** */
@RestController
@RequestMapping("/api/cita")
@RequiredArgsConstructor
public class CitaController {

    private final CitaService citaService;

    @GetMapping("/all")
    public List<CitaResponseDTO> findAll() {
        return citaService.findAll();
    }

    @PostMapping("/create")
    public ResponseEntity<CitaResponseDTO> saveCita(@RequestBody CitaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(citaService.registrar(dto));
    }

    @GetMapping("/search/{id}")
    public CitaResponseDTO findById(@PathVariable Long id) {
        return citaService.findById(id);
    }

    /** Consumido por SigclinMSPacientes vía OpenFeign. */
    @GetMapping("/search-by-paciente/{pacienteId}")
    public List<Cita> findByPacienteId(@PathVariable Long pacienteId) {
        return citaService.findByPacienteId(pacienteId);
    }

    // ---------------------------------------------------------- Reportes

    @GetMapping("/hoy/total")
    public Long obtenerTotalCitasHoy() {
        return citaService.totalCitasHoy();
    }

    @GetMapping("/NCitasXMedico")
    public ResponseEntity<List<NCitasXMedicoDTO>> getNCitasXMedico() {
        List<NCitasXMedicoDTO> lista = citaService.obtenerNCitasPorMedico();
        return lista.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(lista);
    }

    @GetMapping("/CitasPorFecha")
    public ResponseEntity<List<CitasPorFechaDTO>> getCitasPorFecha() {
        List<CitasPorFechaDTO> lista = citaService.obtenerCitasPorFecha();
        return lista.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(lista);
    }

    // ------------------------------------------------ Calendario y agenda

    @GetMapping("/calendario")
    public List<CitaCalendarioDTO> obtenerCitasCalendario(
            @RequestParam(required = false) Long idMedico,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        return citaService.obtenerCitasCalendario(idMedico, fechaInicio, fechaFin);
    }

    @GetMapping("/cupos-libres")
    public List<String> obtenerCuposLibres(
            @RequestParam Long idMedico,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam int duracionMinutos) {
        return citaService.obtenerCuposLibres(idMedico, fecha, duracionMinutos);
    }

    @GetMapping("/agenda-semanal")
    public AgendaSemanalDTO obtenerAgendaSemanal(
            @RequestParam Long idMedico,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        return citaService.obtenerAgendaSemanal(idMedico, fechaInicio, fechaFin);
    }
}
