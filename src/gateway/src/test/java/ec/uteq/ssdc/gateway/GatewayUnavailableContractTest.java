package ec.uteq.ssdc.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayUnavailableContractTest {
    // El socket escucha, pero no responde a las solicitudes HTTP.
    private static final ServerSocket UNRESPONSIVE_SERVICE = openListener();

    @LocalServerPort
    private int gatewayPort;

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("gateway.services.identidad",
                () -> "http://127.0.0.1:" + UNRESPONSIVE_SERVICE.getLocalPort());
    }

    @AfterAll
    static void closeListener() throws IOException {
        UNRESPONSIVE_SERVICE.close();
    }

    @Test
    void unavailableRequiredServiceReturnsProblem503WithinThreeSeconds() throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + gatewayPort + "/api/v1/auth/login"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();
        try (var client = HttpClient.newHttpClient()) {
            long started = System.nanoTime();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            var elapsed = Duration.ofNanos(System.nanoTime() - started);

            assertThat(response.statusCode()).isEqualTo(503);
            assertThat(response.headers().firstValue("Content-Type").orElse(""))
                    .startsWith("application/problem+json");
            assertThat(response.headers().firstValue("Retry-After")).isPresent();
            assertThat(JsonPath.<String>read(response.body(), "$.type"))
                    .isEqualTo("/errores/servicio-no-disponible");
            assertThat(JsonPath.<Integer>read(response.body(), "$.status")).isEqualTo(503);
            assertThat(elapsed).isLessThanOrEqualTo(Duration.ofSeconds(3));
        }
    }

    private static ServerSocket openListener() {
        try {
            return new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"));
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
