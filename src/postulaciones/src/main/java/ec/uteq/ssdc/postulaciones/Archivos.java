package ec.uteq.ssdc.postulaciones;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class Archivos {
    record HojaDeVida(String nombreArchivo, int tamanioBytes, String urlDescarga, Instant venceEn) {}

    private final String baseUrl;
    private final SecretKeySpec clave;

    Archivos(@Value("${ssdc.archivos-url}") String baseUrl,
             @Value("${ssdc.archivos-secreto}") String secreto) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        byte[] bytes = Base64.getDecoder().decode(secreto);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("ARCHIVOS_SECRETO requiere al menos 32 bytes aleatorios en Base64");
        }
        clave = new SecretKeySpec(bytes, "HmacSHA256");
    }

    HojaDeVida enlace(long id, String nombre, int tamanio) {
        long vence = Instant.now().plusSeconds(3600).getEpochSecond();
        String firma = Base64.getUrlEncoder().withoutPadding().encodeToString(firma(id, vence));
        return new HojaDeVida(nombre, tamanio,
                baseUrl + "/archivos/postulaciones/" + id + "?vence=" + vence + "&firma=" + firma,
                Instant.ofEpochSecond(vence));
    }

    void verificar(long id, long vence, String firma) {
        try {
            if (vence > Instant.now().getEpochSecond() &&
                    MessageDigest.isEqual(firma(id, vence), Base64.getUrlDecoder().decode(firma))) {
                return;
            }
        } catch (IllegalArgumentException e) {
            throw Fallo.prohibido();
        }
        throw Fallo.prohibido();
    }

    private byte[] firma(long id, long vence) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(clave);
            return mac.doFinal((id + ":" + vence).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el enlace", e);
        }
    }
}
