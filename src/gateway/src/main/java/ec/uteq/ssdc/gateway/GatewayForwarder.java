package ec.uteq.ssdc.gateway;

import java.net.URI;
import java.time.Duration;
import java.util.Enumeration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class GatewayForwarder {
    private static final long SAFETY_MARGIN_MILLIS = 75;
    private static final long RETRY_DELAY_MILLIS = 200;
    private static final String BROKER_UNAVAILABLE_TYPE = "/errores/broker-no-disponible";
    private static final Set<String> HOP_BY_HOP = Set.of(
            "connection", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailers", "transfer-encoding", "upgrade", "host", "content-length");

    private final GatewayProperties properties;
    private final Map<String, DestinationCircuitBreaker> breakers = new ConcurrentHashMap<>();
    private final JsonMapper json = JsonMapper.builder().build();

    public GatewayForwarder(GatewayProperties properties) {
        this.properties = properties;
    }

    public ResponseEntity<byte[]> forward(
            GatewayRoute route, HttpServletRequest request, byte[] body, AuthenticatedUser user) {
        long budgetMillis = Math.max(1, properties.getTimeoutSeconds() * 1_000L - SAFETY_MARGIN_MILLIS);
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(budgetMillis);
        String baseUrl = properties.getServices().get(route.service());
        if (baseUrl == null || baseUrl.isBlank()) {
            throw unavailable("No hay una URL configurada para el servicio " + route.service(), 1);
        }
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        URI target = UriComponentsBuilder.fromUriString(baseUrl)
                .path(request.getRequestURI())
                .query(request.getQueryString())
                .build(true)
                .toUri();

        HttpHeaders headers = new HttpHeaders();
        copyRequestHeaders(request, user, headers);
        DestinationCircuitBreaker breaker = breakers.computeIfAbsent(route.service(),
                ignored -> new DestinationCircuitBreaker(properties, System::nanoTime));
        int attempts = method == HttpMethod.GET ? 3 : 1;

        for (int attempt = 1; attempt <= attempts; attempt++) {
            if (deadline - System.nanoTime() <= 0) {
                break;
            }
            var permit = breaker.tryAcquire();
            if (permit == null) {
                throw unavailable("El circuito del servicio " + route.service() + " está abierto.",
                        properties.getCircuitBreakerOpenSeconds());
            }
            boolean failed = true;
            try {
                ResponseEntity<byte[]> response = sendWithinBudget(method, target, headers, body, deadline);
                failed = response.getStatusCode().is5xxServerError();
                if (!failed || isBrokerUnavailable(route, method, response)) {
                    return response;
                }
            } catch (DownstreamUnavailableException exception) {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
            } finally {
                breaker.complete(permit, failed);
            }

            if (attempt == attempts || permit.probe()
                    || deadline - System.nanoTime() <= TimeUnit.MILLISECONDS.toNanos(RETRY_DELAY_MILLIS)) {
                break;
            }
            try {
                Thread.sleep(RETRY_DELAY_MILLIS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw unavailable("El servicio " + route.service() + " no está disponible. Intente de nuevo en unos segundos.", 1);
    }

    private ResponseEntity<byte[]> sendWithinBudget(
            HttpMethod method, URI target, HttpHeaders headers, byte[] body, long deadline) {
        long remainingNanos = deadline - System.nanoTime();
        if (remainingNanos <= 0) {
            throw new DownstreamUnavailableException("Se agotó el plazo de la solicitud.");
        }
        long remainingMillis = Math.max(1, TimeUnit.NANOSECONDS.toMillis(remainingNanos));
        var call = new FutureTask<>(() -> sendOnce(method, target, headers, body, remainingMillis));
        Thread.startVirtualThread(call);
        try {
            return call.get(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
        } catch (TimeoutException exception) {
            call.cancel(true);
            throw new DownstreamUnavailableException("Se agotó el plazo de la solicitud.", exception);
        } catch (InterruptedException exception) {
            call.cancel(true);
            Thread.currentThread().interrupt();
            throw new DownstreamUnavailableException("Se interrumpió la llamada al servicio destino.", exception);
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof RestClientException failure) {
                throw new DownstreamUnavailableException("Falló la llamada al servicio destino.", failure);
            }
            throw new IllegalStateException("No se pudo reenviar la solicitud.", exception.getCause());
        }
    }

    private boolean isBrokerUnavailable(GatewayRoute route, HttpMethod method, ResponseEntity<byte[]> response) {
        if (!"convocatorias".equals(route.service()) || method != HttpMethod.POST
                || response.getStatusCode().value() != 503 || !response.hasBody()) {
            return false;
        }
        try {
            MediaType contentType = response.getHeaders().getContentType();
            return contentType != null && MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(contentType)
                    && BROKER_UNAVAILABLE_TYPE.equals(json.readTree(response.getBody()).path("type").asText());
        } catch (JacksonException | IllegalArgumentException exception) {
            return false;
        }
    }

    private ResponseEntity<byte[]> sendOnce(
            HttpMethod method, URI target, HttpHeaders headers, byte[] body, long remainingMillis) {
        int connectTimeout = (int) Math.max(1, Math.min(500, remainingMillis / 4));
        int readTimeout = (int) Math.max(1, remainingMillis - connectTimeout - 25);
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeout));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeout));
        RestClient client = RestClient.builder().requestFactory(requestFactory).build();

        RestClient.RequestBodySpec outgoing = client.method(method).uri(target);
        outgoing.headers(targetHeaders -> targetHeaders.putAll(headers));
        if (body != null && body.length > 0) {
            outgoing.body(body);
        }
        return outgoing.exchange((clientRequest, clientResponse) -> {
                    byte[] responseBody = clientResponse.getBody().readAllBytes();
                    HttpHeaders responseHeaders = new HttpHeaders();
                    clientResponse.getHeaders().forEach((name, values) -> {
                        if (!HOP_BY_HOP.contains(name.toLowerCase(Locale.ROOT))) {
                            responseHeaders.put(name, values);
                        }
                    });
                    return new ResponseEntity<>(responseBody, responseHeaders, clientResponse.getStatusCode());
                });
    }

    private void copyRequestHeaders(HttpServletRequest request, AuthenticatedUser user, HttpHeaders target) {
        Enumeration<String> names = request.getHeaderNames();
        while (names != null && names.hasMoreElements()) {
            String name = names.nextElement();
            String lower = name.toLowerCase(Locale.ROOT);
            if (HOP_BY_HOP.contains(lower) || lower.startsWith("x-usuario-")) {
                continue;
            }
            Enumeration<String> values = request.getHeaders(name);
            while (values.hasMoreElements()) {
                target.add(name, values.nextElement());
            }
        }
        String requestId = request.getHeader("X-Request-Id");
        target.set("X-Request-Id", requestId == null || requestId.isBlank() ? UUID.randomUUID().toString() : requestId);
        if (user != null) {
            target.set("X-Usuario-Id", user.id());
            target.set("X-Usuario-Rol", user.role());
        }
    }

    private GatewayFailure unavailable(String detail, long retryAfter) {
        return new GatewayFailure(HttpStatus.SERVICE_UNAVAILABLE,
                "servicio-no-disponible", "Servicio no disponible", detail, retryAfter);
    }
}
