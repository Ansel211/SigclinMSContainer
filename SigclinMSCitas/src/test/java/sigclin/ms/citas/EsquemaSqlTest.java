package sigclin.ms.citas;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import sigclin.ms.citas.model.Cita;
import sigclin.ms.citas.repository.CitaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba que postgres-init/Citas y db/04.citasDb crean exactamente las columnas
 * de la entidad Cita (ddl-auto=validate falla si falta alguna o cambia el tipo).
 */
@DataJpaTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
// Nunca el PostgreSQL del .env: se usa la base H2 cargada con los scripts
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EsquemaSqlTest {

    @Configuration
    @AutoConfigurationPackage
    static class Config {
    }

    @DynamicPropertySource
    static void baseDeDatos(DynamicPropertyRegistry registry) {
        String url = ScriptsSqlH2.cargar("citas_esquema",
                "postgres-init/Citas/00-init.sql",
                "db/04.citasDb/01.citasDb-schema.sql",
                "db/04.citasDb/02.citasDb-data.sql");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
    }

    @Autowired
    private CitaRepository repository;

    @Test
    void losDatosInicialesUsanLasColumnasRestauradasYEstadoEnMinuscula() {
        List<Cita> citas = repository.findAll(Sort.by("id"));

        assertThat(citas).extracting(Cita::getId).containsExactly(1L, 2L);
        assertThat(citas).extracting(Cita::getEstado).containsOnly("pendiente");
        Cita primera = citas.get(0);
        assertThat(primera.getNombrePaciente()).isEqualTo("Juan Pérez");
        assertThat(primera.getTipoConsulta()).isEqualTo("Consulta general");
        assertThat(primera.getFecha()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(primera.getHora()).isEqualTo(LocalTime.of(9, 0));
        assertThat(primera.getDuracionMinutos()).isEqualTo(30);
        assertThat(primera.getPacienteId()).isEqualTo(1L);
        assertThat(primera.getMedicoId()).isEqualTo(1L);
    }

    @Test
    void laSecuenciaContinuaDespuesDeLosDatosIniciales() {
        Cita nueva = repository.saveAndFlush(Cita.builder()
                .pacienteId(3L).medicoId(1L).fecha(LocalDate.of(2030, 1, 7)).hora(LocalTime.of(8, 0)).build());

        assertThat(nueva.getId()).isEqualTo(3L);
    }
}
