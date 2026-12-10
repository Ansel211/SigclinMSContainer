package sigclin.ms.clinica;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class SigclinMsClinicaApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigclinMsClinicaApplication.class, args);
	}

}
