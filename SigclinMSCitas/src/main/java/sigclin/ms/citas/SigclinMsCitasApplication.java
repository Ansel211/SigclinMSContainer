package sigclin.ms.citas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@SpringBootApplication
public class SigclinMsCitasApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigclinMsCitasApplication.class, args);
	}

}
