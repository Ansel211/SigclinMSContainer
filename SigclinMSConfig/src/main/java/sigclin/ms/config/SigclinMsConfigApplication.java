package sigclin.ms.config;

import org.springframework.cloud.config.server.EnableConfigServer;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableConfigServer
@SpringBootApplication
public class SigclinMsConfigApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigclinMsConfigApplication.class, args);
	}

}
