package ec.uteq.ssdc.postulaciones;

import jakarta.validation.Validator;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

@RestController
class Api {
    private static final String RUTA = "/api/v1/postulaciones";
    private static final String AUTH = HttpHeaders.AUTHORIZATION;
    private static final byte[] MARCA_PDF = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private record Datos(
            @NotBlank @Size(min = 5, max = 120) String nombreCompleto,
            @NotBlank @Email @Size(max = 120) String correoContacto,
            @NotBlank @Size(min = 5, max = 150) String tituloCuartoNivel) {}

    private final Acceso acceso;
    private final Postulaciones postulaciones;
    private final Archivos archivos;
    private final JdbcTemplate db;
    private final Validator validador;

    Api(Acceso acceso, Postulaciones postulaciones, Archivos archivos, JdbcTemplate db, Validator validador) {
        this.acceso = acceso;
        this.postulaciones = postulaciones;
        this.archivos = archivos;
        this.db = db;
        this.validador = validador;
    }

    @PostMapping(path = RUTA, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Postulaciones.Postulacion> crear(
            @RequestHeader(name = AUTH, required = false) String authorization,
            @RequestParam(required = false) String convocatoriaId,
            @RequestParam(required = false) String nombreCompleto,
            @RequestParam(required = false) String correoContacto,
            @RequestParam(required = false) String tituloCuartoNivel,
            @RequestParam(required = false) String aniosExperienciaDocente,
            @RequestParam(required = false) MultipartFile archivo) throws IOException {
        var usuario = acceso.usuario(authorization);
        usuario.exigir("POSTULANTE");
        long convocatoria = entero(convocatoriaId, "convocatoriaId", 1, Long.MAX_VALUE);
        int anios = (int) entero(aniosExperienciaDocente, "aniosExperienciaDocente", 0, 60);
        validar(new Datos(nombreCompleto, correoContacto, tituloCuartoNivel));
        if (archivo == null || archivo.isEmpty() || archivo.getSize() > 5_242_880 ||
                !MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(archivo.getContentType())) {
            throw Fallo.campo("archivo", "se requiere un PDF de hasta 5 MiB");
        }
        byte[] pdf = archivo.getBytes();
        if (pdf.length < MARCA_PDF.length || !Arrays.equals(pdf, 0, MARCA_PDF.length, MARCA_PDF, 0, MARCA_PDF.length)) {
            throw Fallo.campo("archivo", "el encabezado del archivo no corresponde a un PDF");
        }
        String nombre = archivo.getOriginalFilename();
        nombre = nombre == null ? "" : nombre.replace('\\', '/');
        nombre = nombre.substring(nombre.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").strip();
        if (nombre.isEmpty()) {
            nombre = "hoja-de-vida.pdf";
        }
        postulaciones.verificarConvocatoria(convocatoria, authorization);
        var creada = postulaciones.crear(new Postulaciones.Formulario(convocatoria, nombreCompleto,
                correoContacto, tituloCuartoNivel, anios, nombre, pdf), usuario);
        return ResponseEntity.created(URI.create(RUTA + "/" + creada.id()))
                .cacheControl(CacheControl.noStore()).body(creada);
    }

    @GetMapping(RUTA + "/{id}")
    ResponseEntity<Postulaciones.Postulacion> consultar(
            @RequestHeader(name = AUTH, required = false) String authorization, @PathVariable String id) {
        var usuario = acceso.usuario(authorization);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(postulaciones.consultar(entero(id, "id", 1, Long.MAX_VALUE), usuario));
    }

    @PutMapping(path = RUTA + "/{id}/estado", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Postulaciones.Postulacion> cambiar(
            @RequestHeader(name = AUTH, required = false) String authorization,
            @PathVariable String id, @RequestBody JsonNode cambio) {
        var usuario = acceso.usuario(authorization);
        usuario.exigir("EVALUADOR");
        JsonNode estado = cambio.path("estado");
        JsonNode motivo = cambio.path("motivo");
        if (!estado.isString()) {
            throw Fallo.campo("estado", "debe ser una cadena con un estado definido en OpenAPI");
        }
        if (!motivo.isMissingNode() && (!motivo.isString() || motivo.asString().length() > 300)) {
            throw Fallo.campo("motivo", "debe ser una cadena de hasta 300 caracteres");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(postulaciones.cambiarEstado(entero(id, "id", 1, Long.MAX_VALUE),
                        estado.asString(), motivo.isMissingNode() ? null : motivo.asString(), usuario));
    }

    @GetMapping("/archivos/postulaciones/{id}")
    ResponseEntity<byte[]> descargar(@PathVariable long id, @RequestParam long vence, @RequestParam String firma) {
        archivos.verificar(id, vence, firma);
        var pdf = postulaciones.descargar(id);
        String disposicion = ContentDisposition.attachment()
                .filename(pdf.nombre(), StandardCharsets.UTF_8).build().toString();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion).body(pdf.bytes());
    }

    @GetMapping("/health")
    Map<String, String> salud() {
        db.queryForObject("SELECT 1", Integer.class);
        return Map.of("servicio", "postulaciones", "estado", "ok");
    }

    private void validar(Object datos) {
        var errores = validador.validate(datos).stream()
                .map(error -> Map.of("campo", error.getPropertyPath().toString(), "motivo", error.getMessage()))
                .toList();
        if (!errores.isEmpty()) {
            throw Fallo.validacion(errores);
        }
    }

    private long entero(String valor, String campo, long min, long max) {
        try {
            if (valor != null) {
                long numero = Long.parseLong(valor);
                if (numero >= min && numero <= max) {
                    return numero;
                }
            }
        } catch (NumberFormatException e) {
            throw Fallo.campo(campo, "debe ser un entero válido");
        }
        throw Fallo.campo(campo, "debe estar entre " + min + " y " + max);
    }
}
