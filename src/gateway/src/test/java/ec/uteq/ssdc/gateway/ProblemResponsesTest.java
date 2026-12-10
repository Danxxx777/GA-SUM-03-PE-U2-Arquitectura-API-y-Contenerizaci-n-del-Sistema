package ec.uteq.ssdc.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

class ProblemResponsesTest {
    @Test
    void serviceUnavailableUsesProblemJsonAndRetryAfter() {
        var response = ProblemResponses.create(HttpStatus.SERVICE_UNAVAILABLE,
                "servicio-no-disponible", "Servicio no disponible", "No responde.",
                "/api/v1/convocatorias", 1);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("1");
        assertThat(response.getBody().getType().toString()).isEqualTo("/errores/servicio-no-disponible");
    }
}
