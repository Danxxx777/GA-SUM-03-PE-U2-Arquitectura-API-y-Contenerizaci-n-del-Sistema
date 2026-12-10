package ec.uteq.ssdc.notificaciones;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// GET /health segun la seccion 5 del contrato.
@RestController
public class HealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("servicio", "notificaciones", "estado", "ok");
    }
}
