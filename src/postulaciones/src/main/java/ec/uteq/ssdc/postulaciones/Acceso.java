package ec.uteq.ssdc.postulaciones;

import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class Acceso {
    static final Set<String> ROLES = Set.of("POSTULANTE", "EVALUADOR", "REVISOR", "ADMINISTRADOR");

    record Usuario(UUID id, String rol) {
        void exigir(String rolPermitido) {
            if (!rolPermitido.equals(rol)) {
                throw Fallo.prohibido();
            }
        }
    }

    private record Clave(String alg, String pem) {}

    private final RestClient cliente;
    private final String identidadUrl;
    private final String emisor;
    private NimbusJwtDecoder decoder;
    private Instant renovarEn = Instant.EPOCH;

    Acceso(RestClient cliente, @Value("${ssdc.identidad-url}") String identidadUrl,
           @Value("${ssdc.jwt-issuer}") String emisor) {
        this.cliente = cliente;
        this.identidadUrl = identidadUrl;
        this.emisor = emisor;
    }

    Usuario usuario(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new Fallo(401, "no-autenticado", "No autenticado", "Falta el token de acceso.");
        }
        if (!authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw tokenInvalido();
        }
        Jwt jwt;
        UUID id;
        String rol;
        try {
            jwt = decoder().decode(authorization.substring(7).trim());
            id = UUID.fromString(jwt.getSubject());
            rol = jwt.getClaimAsString("rol");
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            throw tokenInvalido();
        }
        if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(Instant.now()) ||
                "refresh".equals(jwt.getClaimAsString("typ"))) {
            throw tokenInvalido();
        }
        if (rol == null || !ROLES.contains(rol)) {
            throw Fallo.prohibido();
        }
        return new Usuario(id, rol);
    }

    private synchronized NimbusJwtDecoder decoder() {
        if (Instant.now().isBefore(renovarEn)) {
            return decoder;
        }
        try {
            var clave = cliente.get().uri(identidadUrl + "/api/v1/auth/public-key")
                    .retrieve().body(Clave.class);
            if (clave == null || !"RS256".equals(clave.alg()) || clave.pem() == null) {
                throw new IllegalArgumentException("Clave RS256 ausente");
            }
            String base64 = clave.pem().replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "").replaceAll("\\s", "");
            var spec = new X509EncodedKeySpec(Base64.getDecoder().decode(base64));
            var rsa = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
            var nuevo = NimbusJwtDecoder.withPublicKey(rsa).signatureAlgorithm(SignatureAlgorithm.RS256).build();
            nuevo.setJwtValidator(JwtValidators.createDefaultWithIssuer(emisor));
            decoder = nuevo;
            renovarEn = Instant.now().plusSeconds(60);
            return decoder;
        } catch (RestClientException | IllegalArgumentException | java.security.GeneralSecurityException e) {
            throw Fallo.noDisponible("No se pudo consultar la clave pública de identidad.");
        }
    }

    private static Fallo tokenInvalido() {
        return new Fallo(401, "token-invalido", "No autenticado", "El token de acceso no es válido o venció.");
    }
}
