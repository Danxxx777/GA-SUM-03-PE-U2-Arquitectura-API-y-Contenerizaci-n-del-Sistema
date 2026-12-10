package ec.uteq.ssdc.notificaciones;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import org.springframework.boot.json.JsonParserFactory;

/** Convierte el cuerpo JSON del evento (contrato, seccion 7) en una Notificacion. */
final class LectorEventos {

    static final String TIPO_ESPERADO = "ConvocatoriaPublicada";

    private LectorEventos() {
    }

    /** Lanza IllegalArgumentException si el cuerpo no es JSON o no tiene la forma del contrato. */
    static Notificacion leer(String cuerpo, Instant recibidoEn) {
        Map<String, Object> evento = JsonParserFactory.getJsonParser().parseMap(cuerpo);
        if (!(evento.get("eventId") instanceof String eventId) || eventId.isBlank()) {
            throw new IllegalArgumentException("Falta eventId");
        }
        if (!TIPO_ESPERADO.equals(evento.get("tipo"))) {
            throw new IllegalArgumentException("Tipo de evento no soportado: " + evento.get("tipo"));
        }
        if (!(evento.get("datos") instanceof Map<?, ?> datos)) {
            throw new IllegalArgumentException("Falta datos");
        }
        if (!(datos.get("convocatoriaId") instanceof Number id)) {
            throw new IllegalArgumentException("Falta datos.convocatoriaId");
        }
        if (!(datos.get("titulo") instanceof String titulo)) {
            throw new IllegalArgumentException("Falta datos.titulo");
        }
        return new Notificacion(eventId, TIPO_ESPERADO, id.longValue(), titulo,
                recibidoEn.truncatedTo(ChronoUnit.SECONDS).toString());
    }
}
