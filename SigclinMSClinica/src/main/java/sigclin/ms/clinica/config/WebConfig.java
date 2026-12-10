package sigclin.ms.clinica.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sigclin.ms.clinica.auditoria.AuditoriaInterceptor;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AuditoriaInterceptor auditoriaInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Actuator y Swagger quedan fuera: no están bajo /api
        registry.addInterceptor(auditoriaInterceptor).addPathPatterns("/api/**");
    }
}
