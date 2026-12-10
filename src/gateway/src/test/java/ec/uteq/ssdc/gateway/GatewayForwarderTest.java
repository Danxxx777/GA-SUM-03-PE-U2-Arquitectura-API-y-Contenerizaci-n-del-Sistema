package ec.uteq.ssdc.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;

class GatewayForwarderTest {
    @Test
    void unavailableDestinationReturns503WithinThreeSeconds() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }

        GatewayProperties properties = new GatewayProperties();
        properties.getServices().put("identidad", "http://127.0.0.1:" + closedPort);
        GatewayForwarder forwarder = new GatewayForwarder(properties);
        GatewayRoute login = new GatewayRoute("identidad", Set.of(), true);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");

        long started = System.nanoTime();
        assertThatThrownBy(() -> forwarder.forward(login, request, "{}".getBytes(), null))
                .isInstanceOf(GatewayFailure.class)
                .satisfies(error -> assertThat(((GatewayFailure) error).getStatus())
                        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);

        assertThat(elapsed).isLessThan(Duration.ofSeconds(3));
    }

    @Test
    void preservesBrokerProblemAndCountsItTowardOpeningTheCircuit() throws Exception {
        var calls = new AtomicInteger();
        byte[] problem = """
                {"type":"/errores/broker-no-disponible","status":503,"detail":"RabbitMQ no responde"}
                """.getBytes(StandardCharsets.UTF_8);
        HttpServer service = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        service.createContext("/api/v1/convocatorias", exchange -> {
            calls.incrementAndGet();
            try (exchange) {
                if ("GET".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(200, -1);
                } else {
                    exchange.getResponseHeaders().set("Content-Type", "application/problem+json");
                    exchange.sendResponseHeaders(503, problem.length);
                    exchange.getResponseBody().write(problem);
                }
            }
        });
        service.start();
        try {
            var properties = new GatewayProperties();
            properties.getServices().put("convocatorias", "http://127.0.0.1:" + service.getAddress().getPort());
            var forwarder = new GatewayForwarder(properties);
            var route = new GatewayRoute("convocatorias", Set.of(), false);
            var publish = new MockHttpServletRequest("POST", "/api/v1/convocatorias/2/publicar");
            var list = new MockHttpServletRequest("GET", "/api/v1/convocatorias");

            for (int attempt = 0; attempt < 5; attempt++) {
                assertThat(forwarder.forward(route, list, null, null).getStatusCode()).isEqualTo(HttpStatus.OK);
                var response = forwarder.forward(route, publish, null, null);
                assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
                assertThat(response.getBody()).containsExactly(problem);
            }

            assertThatThrownBy(() -> forwarder.forward(route, list, null, null))
                    .isInstanceOfSatisfying(GatewayFailure.class, failure -> {
                        assertThat(failure.getCode()).isEqualTo("servicio-no-disponible");
                        assertThat(failure.getRetryAfterSeconds()).isEqualTo(15);
                    });
            assertThat(calls.get()).isEqualTo(10);
        } finally {
            service.stop(0);
        }
    }
}
