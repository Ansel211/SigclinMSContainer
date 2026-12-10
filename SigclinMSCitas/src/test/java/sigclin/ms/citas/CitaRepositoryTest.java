package sigclin.ms.citas;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Configuration;
import sigclin.ms.citas.dto.CitasPorFechaDTO;
import sigclin.ms.citas.dto.CitasPorMedicoDTO;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida contra H2 las consultas JPQL de reportes (si una consulta fuera
 * inválida, SigclinMSCitas no arrancaría).
 */
@DataJpaTest(properties = "spring.cloud.config.enabled=false")
// Siempre H2 en memoria: el .env local apunta a un PostgreSQL real y el test usa create-drop
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class CitaRepositoryTest {

    /** Configuración mínima: evita cargar la aplicación completa (Feign, Eureka). */
    @Configuration
    @AutoConfigurationPackage
    static class Config {
    }

    @Autowired
    private CitaRepository repository;

    private final LocalDate lunes = LocalDate.of(2030, 1, 7);
    private final LocalDate martes = LocalDate.of(2030, 1, 8);

    private Cita cita(Long medicoId, LocalDate fecha, String hora, String estado) {
        return Cita.builder().medicoId(medicoId).pacienteId(1L).fecha(fecha)
                .hora(LocalTime.parse(hora)).estado(estado).build();
    }

    @BeforeEach
    void datos() {
        repository.saveAll(List.of(
                cita(1L, lunes, "09:00", "pendiente"),
                cita(1L, lunes, "10:00", "cancelada"),
                cita(1L, martes, "09:00", "pendiente"),
                cita(2L, martes, "11:00", "pendiente")));
    }

    @Test
    void valoresPorDefectoDelBuilder() {
        Cita c = Cita.builder().build();
        assertThat(c.getDuracionMinutos()).isEqualTo(30);
        assertThat(c.getEstado()).isEqualTo("pendiente");
    }

    @Test
    void contarCitasPorMedico() {
        assertThat(repository.contarCitasPorMedico())
                .containsExactlyInAnyOrder(new CitasPorMedicoDTO(1L, 3L), new CitasPorMedicoDTO(2L, 1L));
    }

    @Test
    void contarCitasPorFechaOrdenadoYConFechaTexto() {
        assertThat(repository.contarCitasPorFecha())
                .containsExactly(new CitasPorFechaDTO("2030-01-07", 2L), new CitasPorFechaDTO("2030-01-08", 2L));
    }

    @Test
    void consultasDerivadas() {
        assertThat(repository.countByFecha(lunes)).isEqualTo(2);
        assertThat(repository.findByMedicoIdAndFecha(1L, martes)).hasSize(1);
        assertThat(repository.findByMedicoIdAndFechaBetween(1L, lunes, martes)).hasSize(3);
        assertThat(repository.findByFechaBetween(martes, martes)).hasSize(2);
        assertThat(repository.findAllByPacienteId(1L)).hasSize(4);
    }
}
