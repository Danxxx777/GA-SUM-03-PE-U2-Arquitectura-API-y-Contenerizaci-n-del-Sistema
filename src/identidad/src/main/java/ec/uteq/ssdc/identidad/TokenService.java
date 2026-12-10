package ec.uteq.ssdc.identidad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

/**
 * Emision y lectura de tokens (contrato, seccion 3).
 * Acceso: JWT RS256 de 15 min con iss, sub, rol, iat, exp y jti.
 * Refresh: JWT RS256 de 7 dias con typ=refresh; en la base solo se guarda su SHA-256.
 */
@Service
public class TokenService {

    private final ClavesRsa claves;
    private final RefreshTokenRepository refreshTokens;
    private final String issuer;
    private final String kid;
    private final Duration vidaAcceso;
    private final Duration vidaRefresh;

    public TokenService(ClavesRsa claves, RefreshTokenRepository refreshTokens,
                        @Value("${identidad.jwt.issuer}") String issuer,
                        @Value("${identidad.jwt.kid}") String kid,
                        @Value("${identidad.jwt.access-minutes}") long minutosAcceso,
                        @Value("${identidad.jwt.refresh-days}") long diasRefresh) {
        this.claves = claves;
        this.refreshTokens = refreshTokens;
        this.issuer = issuer;
        this.kid = kid;
        this.vidaAcceso = Duration.ofMinutes(minutosAcceso);
        this.vidaRefresh = Duration.ofDays(diasRefresh);
    }

    /** Emite un token de acceso y un refresh, y guarda el hash del refresh. */
    public Map<String, Object> emitirPar(Usuario usuario) {
        Instant ahora = Instant.now();

        String acceso = Jwts.builder()
                .setHeaderParam("kid", kid)
                .setIssuer(issuer)
                .setSubject(usuario.getId().toString())
                .claim("rol", usuario.getRol())
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(ahora.plus(vidaAcceso)))
                .setId(UUID.randomUUID().toString())
                .signWith(claves.privada(), SignatureAlgorithm.RS256)
                .compact();

        UUID jtiRefresh = UUID.randomUUID();
        Instant expiraRefresh = ahora.plus(vidaRefresh);
        String refresh = Jwts.builder()
                .setHeaderParam("kid", kid)
                .setIssuer(issuer)
                .setSubject(usuario.getId().toString())
                .claim("typ", "refresh")
                .setIssuedAt(Date.from(ahora))
                .setExpiration(Date.from(expiraRefresh))
                .setId(jtiRefresh.toString())
                .signWith(claves.privada(), SignatureAlgorithm.RS256)
                .compact();

        refreshTokens.save(new RefreshToken(jtiRefresh, usuario.getId(), hash(refresh),
                expiraRefresh.atOffset(ZoneOffset.UTC)));

        return Map.of(
                "accessToken", acceso,
                "refreshToken", refresh,
                "tokenType", "Bearer",
                "expiresIn", vidaAcceso.toSeconds());
    }

    /** Verifica firma, emisor, vencimiento y tipo. Vacio si el token no sirve como refresh. */
    public Optional<Claims> leerRefresh(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(claves.publica())
                    .requireIssuer(issuer)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            boolean esRefresh = "refresh".equals(claims.get("typ", String.class)) && claims.getId() != null;
            return esRefresh ? Optional.of(claims) : Optional.empty();
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
     * SHA-256 del refresh. Basta porque es un valor largo y aleatorio;
     * bcrypt ademas solo considera los primeros 72 bytes y el JWT es mas largo.
     */
    public static String hash(String token) {
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
