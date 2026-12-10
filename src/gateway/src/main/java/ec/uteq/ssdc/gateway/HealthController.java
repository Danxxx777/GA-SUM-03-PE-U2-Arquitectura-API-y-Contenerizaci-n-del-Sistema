package ec.uteq.ssdc.gateway;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// GET /health segun la seccion 5 del contrato: {"servicio": "<nombre>", "estado": "ok"}
@RestController
public class HealthController {

    @Value("${spring.application.name}")
    private String servicio;

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("servicio", servicio, "estado", "ok");
    }
}
