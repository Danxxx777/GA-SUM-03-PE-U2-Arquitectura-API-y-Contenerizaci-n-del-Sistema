package ec.uteq.ssdc.identidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

/** Prueba de los tokens sin base de datos: las claves se generan en una carpeta temporal. */
class TokenServiceTest {

    @TempDir
    Path carpeta;

    private TokenService crearServicio() throws Exception {
        ClavesRsa claves = new ClavesRsa(carpeta.toString());
        return new TokenService(claves, mock(RefreshTokenRepository.class), "ssdc-identidad", "ssdc-1", 15, 7);
    }

    @Test
    void elTokenDeAccesoTieneLosClaimsDelContratoYSeVerificaConLaClavePublica() throws Exception {
        TokenService servicio = crearServicio();
        Map<String, Object> par = servicio.emitirPar(new Usuario("admin", "x", "ADMINISTRADOR"));

        ClavesRsa claves = new ClavesRsa(carpeta.toString());
        Claims claims = Jwts.parserBuilder().setSigningKey(claves.publica())
                .requireIssuer("ssdc-identidad").build()
                .parseClaimsJws((String) par.get("accessToken")).getBody();

        assertEquals("ADMINISTRADOR", claims.get("rol"));
        assertEquals(900L, par.get("expiresIn"));
        assertEquals(900, (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000);
        assertTrue(claims.getId() != null && claims.getSubject() != null);
    }

    @Test
    void elTokenDeAccesoNoSirveComoRefresh() throws Exception {
        TokenService servicio = crearServicio();
        Map<String, Object> par = servicio.emitirPar(new Usuario("admin", "x", "ADMINISTRADOR"));

        assertTrue(servicio.leerRefresh((String) par.get("accessToken")).isEmpty());
        assertTrue(servicio.leerRefresh((String) par.get("refreshToken")).isPresent());
    }

    @Test
    void lasClavesNoSeRegeneranAlReiniciar() throws Exception {
        new ClavesRsa(carpeta.toString());
        String antes = Files.readString(carpeta.resolve("privada.pem"));
        new ClavesRsa(carpeta.toString());
        assertEquals(antes, Files.readString(carpeta.resolve("privada.pem")));
    }
}
