package sigclin.ms.clinica.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class RecetaServiceTest {

    private final RecetaService service = new RecetaService(null, null, null, "America/Lima");

    @Test
    void laFirmaDigitalTieneElFormatoDelMonolito() {
        String firma = service.generarFirmaDigital(1L, 3L, "Faringitis aguda");

        int anio = LocalDate.now(ZoneId.of("America/Lima")).getYear();
        assertThat(firma).matches("SIGCLIN-REC-" + anio + "-[0-9A-F]{12}");
    }

    @Test
    void cadaFirmaEsDistintaAunqueLosDatosSeanIguales() {
        // La semilla incluye System.nanoTime(), igual que en el monolito
        assertThat(service.generarFirmaDigital(1L, 3L, "Faringitis aguda"))
                .isNotEqualTo(service.generarFirmaDigital(1L, 3L, "Faringitis aguda"));
    }
}
