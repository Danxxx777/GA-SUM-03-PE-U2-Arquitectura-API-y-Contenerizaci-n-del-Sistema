package ec.uteq.ssdc.postulaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class Aplicacion {
    public static void main(String[] args) {
        SpringApplication.run(Aplicacion.class, args);
    }

    @Bean
    RestClient clienteInterno() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(600);
        factory.setReadTimeout(1000);
        return RestClient.builder().requestFactory(factory).build();
    }
}
