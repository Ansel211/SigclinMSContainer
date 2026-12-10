package sigclin.ms.clinica.auditoria;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditoriaInterceptorTest {

    @Test
    void aceptaIpsLiteralesYLasNormaliza() {
        assertThat(AuditoriaInterceptor.normalizarIp("203.0.113.9")).isEqualTo("203.0.113.9");
        assertThat(AuditoriaInterceptor.normalizarIp(" 10.0.0.5 ")).isEqualTo("10.0.0.5");
        assertThat(AuditoriaInterceptor.normalizarIp("::ffff:10.0.0.5")).isEqualTo("10.0.0.5");
        assertThat(AuditoriaInterceptor.normalizarIp("::1")).isEqualTo("0:0:0:0:0:0:0:1");
        assertThat(AuditoriaInterceptor.normalizarIp("[::1]")).isEqualTo("0:0:0:0:0:0:0:1");
        assertThat(AuditoriaInterceptor.normalizarIp("fe80::1%eth0")).isEqualTo("fe80:0:0:0:0:0:0:1");
    }

    @Test
    void descartaLoQueNoEsUnaIp() {
        // ip_origen es inet: un valor inválido haría fallar el INSERT de auditoría
        assertThat(AuditoriaInterceptor.normalizarIp(null)).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("  ")).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("servidor.ejemplo.com")).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("999.1.1.1")).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("1.2.3.4, 5.6.7.8")).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("1.2.3.4'); DROP TABLE x;--")).isNull();
        assertThat(AuditoriaInterceptor.normalizarIp("::zz")).isNull();
    }
}
