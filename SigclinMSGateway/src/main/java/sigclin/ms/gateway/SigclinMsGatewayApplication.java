package sigclin.ms.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@EnableDiscoveryClient
@SpringBootApplication
public class SigclinMsGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(SigclinMsGatewayApplication.class, args);
	}

}
