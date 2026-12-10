package ec.uteq.ssdc.identidad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Par de claves RSA del JWT (contrato, seccion 2).
 * Se genera la primera vez que arranca el servicio y se guarda en el volumen
 * identidad-claves. La privada nunca sale de aqui; la publica se entrega por
 * GET /api/v1/auth/public-key.
 */
@Component
public class ClavesRsa {

    private final PrivateKey privada;
    private final PublicKey publica;
    private final String publicaPem;

    public ClavesRsa(@Value("${identidad.claves.dir}") String directorio)
            throws IOException, GeneralSecurityException {
        Path rutaPrivada = Path.of(directorio, "privada.pem");
        Path rutaPublica = Path.of(directorio, "publica.pem");

        if (Files.notExists(rutaPrivada)) {
            KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
            generador.initialize(2048);
            KeyPair par = generador.generateKeyPair();
            Files.writeString(rutaPrivada, aPem("PRIVATE KEY", par.getPrivate().getEncoded()));
            // Solo el usuario del contenedor puede leer la clave privada.
            try {
                Files.setPosixFilePermissions(rutaPrivada, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException e) {
                // Windows no tiene permisos POSIX (solo pasa al correr las pruebas fuera de Docker).
            }
            Files.writeString(rutaPublica, aPem("PUBLIC KEY", par.getPublic().getEncoded()));
        }

        KeyFactory fabrica = KeyFactory.getInstance("RSA");
        this.privada = fabrica.generatePrivate(new PKCS8EncodedKeySpec(desdePem(Files.readString(rutaPrivada))));
        this.publicaPem = Files.readString(rutaPublica);
        this.publica = fabrica.generatePublic(new X509EncodedKeySpec(desdePem(publicaPem)));
    }

    public PrivateKey privada() { return privada; }
    public PublicKey publica() { return publica; }
    public String publicaPem() { return publicaPem; }

    private static String aPem(String tipo, byte[] contenido) {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(contenido);
        return "-----BEGIN " + tipo + "-----\n" + base64 + "\n-----END " + tipo + "-----\n";
    }

    private static byte[] desdePem(String pem) {
        String base64 = pem.replaceAll("-----(BEGIN|END) [A-Z ]+-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }
}
