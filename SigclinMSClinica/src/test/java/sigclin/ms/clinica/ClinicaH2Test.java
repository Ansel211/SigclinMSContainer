package sigclin.ms.clinica;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import sigclin.ms.clinica.client.MedicoClient;
import sigclin.ms.clinica.client.PacienteClient;

/**
 * Aplicación completa sobre H2 (modo PostgreSQL) cargada con postgres-init/Clinica y
 * db/05.clinicaDb: con ddl-auto=validate el contexto no arranca si los scripts no
 * coinciden con las entidades. Nunca usa el PostgreSQL del .env ni Eureka/Config Server,
 * y los microservicios de pacientes y médicos se simulan.
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@AutoConfigureMockMvc
abstract class ClinicaH2Test {

    @MockitoBean
    protected PacienteClient pacienteClient;

    @MockitoBean
    protected MedicoClient medicoClient;

    @DynamicPropertySource
    static void baseDeDatos(DynamicPropertyRegistry registry) {
        String url = ScriptsSqlH2.cargar("clinica_test",
                "postgres-init/Clinica/00-init.sql",
                "db/05.clinicaDb/01.clinicaDb-schema.sql",
                "db/05.clinicaDb/02.clinicaDb-data.sql");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
    }
}
