package sigclin.ms.pacientes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class SigclinMsPacientesApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigclinMsPacientesApplication.class, args);
	}

}
