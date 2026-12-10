package sigclin.ms.pacientes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import sigclin.ms.pacientes.model.Paciente;
import sigclin.ms.pacientes.repository.IPacienteRepository;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Comprueba que postgres-init/Pacientes y db/03.pacientesDb crean exactamente las
 * columnas de la entidad Paciente (ddl-auto=validate falla si falta alguna o cambia el tipo).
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
        String url = ScriptsSqlH2.cargar("pacientes_esquema",
                "postgres-init/Pacientes/00-init.sql",
                "db/03.pacientesDb/01.pacientesDb-schema.sql",
                "db/03.pacientesDb/02.pacientesDb-data.sql");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
    }

    @Autowired
    private IPacienteRepository repository;

    @Test
    void losDatosInicialesLlenanTodasLasColumnasRestauradas() {
        List<Paciente> pacientes = repository.findAll(Sort.by("idPaciente"));

        assertThat(pacientes).extracting(Paciente::getIdPaciente).containsExactly(1L, 2L, 3L);
        Paciente juan = pacientes.get(0);
        assertThat(juan.getNombres()).isEqualTo("Juan");
        assertThat(juan.getApellidoPaterno()).isEqualTo("Pérez");
        assertThat(juan.getApellidoMaterno()).isEqualTo("Quispe");
        assertThat(juan.getNumDocumento()).isEqualTo("71234561");
        assertThat(juan.getTelefono()).isEqualTo("987654321");
        assertThat(juan.getDireccion()).isEqualTo("Av. Arequipa 123, Lima");
        assertThat(juan.getFechaNacimiento()).isEqualTo(LocalDate.of(1985, 4, 12));
    }

    @Test
    void laSecuenciaContinuaDespuesDeLosDatosIniciales() {
        Paciente nuevo = repository.saveAndFlush(Paciente.builder()
                .nombres("Ana").apellidoPaterno("Torres").numDocumento("71234564").build());

        assertThat(nuevo.getIdPaciente()).isEqualTo(4L);
    }
}
