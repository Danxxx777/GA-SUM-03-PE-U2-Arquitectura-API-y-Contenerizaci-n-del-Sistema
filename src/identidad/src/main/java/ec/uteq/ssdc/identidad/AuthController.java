package ec.uteq.ssdc.identidad;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Endpoints de identidad (contrato, seccion 5). */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record SolicitudLogin(@NotBlank @Size(max = 100) String usuario,
                                 @NotBlank @Size(max = 72) String clave) {
    }

    public record SolicitudRefresh(@NotBlank String refreshToken) {
    }

    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository refreshTokens;
    private final TokenService tokens;
    private final ClavesRsa claves;
    private final BCryptPasswordEncoder bcrypt;

    public AuthController(UsuarioRepository usuarios, RefreshTokenRepository refreshTokens,
                          TokenService tokens, ClavesRsa claves, BCryptPasswordEncoder bcrypt) {
        this.usuarios = usuarios;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.claves = claves;
        this.bcrypt = bcrypt;
    }

    @PostMapping("/login")
    @Transactional
    public Map<String, Object> login(@Valid @RequestBody SolicitudLogin datos) {
        Usuario usuario = usuarios.findByUsuario(datos.usuario())
                // Mismo error si el usuario no existe o la clave falla: no se revela cual.
                .filter(u -> u.isActivo() && bcrypt.matches(datos.clave(), u.getClaveHash()))
                .orElseThrow(() -> new ErrorProblema(401, "credenciales-invalidas",
                        "Credenciales inválidas", "El usuario o la clave no son correctos."));
        return tokens.emitirPar(usuario);
    }

    @PostMapping("/refresh")
    @Transactional
    public Map<String, Object> refresh(@Valid @RequestBody SolicitudRefresh datos) {
        Claims claims = tokens.leerRefresh(datos.refreshToken()).orElseThrow(AuthController::refreshInvalido);

        RefreshToken guardado = refreshTokens.findById(UUID.fromString(claims.getId()))
                .filter(r -> !r.isRevocado())
                .filter(r -> r.getHash().equals(TokenService.hash(datos.refreshToken())))
                .filter(r -> r.getExpiraEn().isAfter(OffsetDateTime.now()))
                .orElseThrow(AuthController::refreshInvalido);

        Usuario usuario = usuarios.findById(guardado.getUsuarioId())
                .filter(Usuario::isActivo)
                .orElseThrow(AuthController::refreshInvalido);

        // Rotacion: el refresh usado queda revocado y se emite un par nuevo.
        guardado.revocar();
        return tokens.emitirPar(usuario);
    }

    @GetMapping("/public-key")
    public Map<String, String> clavePublica() {
        return Map.of("alg", "RS256", "kid", "ssdc-1", "pem", claves.publicaPem());
    }

    private static ErrorProblema refreshInvalido() {
        return new ErrorProblema(401, "refresh-invalido", "Refresh inválido",
                "El token de renovación está vencido, revocado o no existe. Inicie sesión de nuevo.");
    }
}
