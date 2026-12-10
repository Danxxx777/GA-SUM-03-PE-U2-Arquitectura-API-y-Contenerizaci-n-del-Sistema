package ec.uteq.ssdc.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class JwtAuthenticator {
    private static final Set<String> KNOWN_ROLES = Set.of("ADMINISTRADOR", "REVISOR", "EVALUADOR", "POSTULANTE");
    private final PublicKeyProvider keys;
    private final GatewayProperties properties;

    public JwtAuthenticator(PublicKeyProvider keys, GatewayProperties properties) {
        this.keys = keys;
        this.properties = properties;
    }

    public AuthenticatedUser authenticate(String authorization) {
        if (keys.get() == null) {
            throw new GatewayFailure(HttpStatus.SERVICE_UNAVAILABLE, "servicio-no-disponible",
                    "Servicio no disponible", "La clave pública de identidad todavía no está disponible.", 1);
        }
        if (authorization == null || !authorization.startsWith("Bearer ") || authorization.length() <= 7) {
            throw new GatewayFailure(HttpStatus.UNAUTHORIZED, "no-autenticado",
                    "No autenticado", "Se requiere un token Bearer.");
        }
        try {
            Jws<Claims> parsed = Jwts.parserBuilder()
                    .setSigningKey(keys.get())
                    .requireIssuer(properties.getJwtIssuer())
                    .build()
                    .parseClaimsJws(authorization.substring(7));
            if (!SignatureAlgorithm.RS256.getValue().equals(parsed.getHeader().getAlgorithm())) {
                throw new JwtException("Solo se admite RS256");
            }
            String userId = parsed.getBody().getSubject();
            String role = parsed.getBody().get("rol", String.class);
            if (userId == null || role == null || parsed.getBody().getExpiration() == null ||
                    parsed.getBody().getIssuedAt() == null || parsed.getBody().getId() == null ||
                    !KNOWN_ROLES.contains(role)) {
                throw new JwtException("Faltan claims requeridos");
            }
            return new AuthenticatedUser(userId, role);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new GatewayFailure(HttpStatus.UNAUTHORIZED, "token-invalido",
                    "Token inválido", "El token está vencido, mal firmado o malformado.");
        }
    }
}
