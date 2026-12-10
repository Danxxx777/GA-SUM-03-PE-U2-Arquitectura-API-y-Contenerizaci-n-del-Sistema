package ec.uteq.ssdc.gateway;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

@Component
public class PublicKeyProvider implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PublicKeyProvider.class);
    private static final Duration RETRY_DELAY = Duration.ofSeconds(2);
    private static final Duration INITIAL_WAIT = Duration.ofSeconds(60);

    private final GatewayProperties properties;
    private final AtomicReference<RSAPublicKey> publicKey = new AtomicReference<>();

    public PublicKeyProvider(GatewayProperties properties) {
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        Thread.ofVirtual().name("gateway-public-key-loader").start(this::loadKey);
    }

    public RSAPublicKey get() {
        return publicKey.get();
    }

    private void loadKey() {
        String identityUrl = properties.getServices().get("identidad");
        long initialDeadline = System.nanoTime() + INITIAL_WAIT.toNanos();
        boolean initialWaitReported = false;
        while (!Thread.currentThread().isInterrupted()) {
            try {
                SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
                requestFactory.setConnectTimeout(Duration.ofSeconds(1));
                requestFactory.setReadTimeout(Duration.ofSeconds(1));
                PublicKeyResponse response = RestClient.builder()
                        .baseUrl(identityUrl)
                        .requestFactory(requestFactory)
                        .build()
                        .get()
                        .uri("/api/v1/auth/public-key")
                        .retrieve()
                        .body(PublicKeyResponse.class);
                if (response == null || !"RS256".equals(response.alg()) || response.pem() == null) {
                    throw new IllegalStateException("Identidad devolvió una clave pública inválida");
                }
                publicKey.set(parsePem(response.pem()));
                log.info("Clave pública RS256 cargada desde identidad");
                return;
            } catch (Exception exception) {
                log.warn("No se pudo obtener la clave pública de identidad; se reintentará: {}", exception.getMessage());
                if (!initialWaitReported && System.nanoTime() >= initialDeadline) {
                    log.error("Identidad no entregó la clave pública en 60 segundos; se seguirá reintentando y las rutas protegidas responderán 503 mientras tanto");
                    initialWaitReported = true;
                }
                try {
                    Thread.sleep(RETRY_DELAY);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }

    private RSAPublicKey parsePem(String pem) throws Exception {
        String base64 = pem.replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(base64);
        return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
    }

    public record PublicKeyResponse(String alg, String kid, String pem) {}
}
