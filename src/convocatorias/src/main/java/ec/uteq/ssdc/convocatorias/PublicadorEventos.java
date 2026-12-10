package ec.uteq.ssdc.convocatorias;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Publica el evento ConvocatoriaPublicada en el exchange ssdc.eventos (contrato, seccion 7).
 * El mensaje es persistente y se espera la confirmacion del broker; si no llega, se lanza
 * el error broker-no-disponible (503) y quien llama no debe cambiar ningun estado.
 * La conexion al broker tiene un plazo propio: con RabbitMQ detenido, Docker tarda unos
 * 4 s en responder que el nombre ya no existe, mas que el plazo de 3 s del gateway.
 */
@Component
public class PublicadorEventos {

    static final String EXCHANGE = "ssdc.eventos";
    static final String CLAVE = "convocatoria.publicada";
    static final long ESPERA_CONFIRMACION_MS = 3000;

    private static final Logger log = LoggerFactory.getLogger(PublicadorEventos.class);

    private final RabbitTemplate rabbit;
    private final long esperaConexionMs;

    public PublicadorEventos(RabbitTemplate rabbit,
                             @Value("${convocatorias.espera-conexion-ms:2000}") long esperaConexionMs) {
        this.rabbit = rabbit;
        this.esperaConexionMs = esperaConexionMs;
    }

    public void convocatoriaPublicada(Long convocatoriaId, String titulo) {
        String eventId = UUID.randomUUID().toString();
        String cuerpo = cuerpo(eventId, Instant.now(), convocatoriaId, titulo);
        Message mensaje = MessageBuilder.withBody(cuerpo.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding("UTF-8")
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(eventId)
                .build();
        try {
            obtenerConexion();
            rabbit.invoke(operaciones -> {
                operaciones.send(EXCHANGE, CLAVE, mensaje);
                operaciones.waitForConfirmsOrDie(ESPERA_CONFIRMACION_MS);
                return null;
            });
            log.info("Evento {} publicado para la convocatoria {}", eventId, convocatoriaId);
        } catch (RuntimeException e) {
            log.warn("No se pudo publicar el evento de la convocatoria {}: {}", convocatoriaId, e.toString());
            throw new ErrorProblema(503, "broker-no-disponible", "Broker no disponible",
                    "No se pudo publicar el evento en RabbitMQ. La convocatoria no cambió de estado.");
        }
    }

    /**
     * Abre la conexion al broker con un plazo duro. Si no se obtiene a tiempo no se envia nada,
     * asi que fallar aqui no deja ningun evento publicado.
     */
    private void obtenerConexion() {
        FutureTask<Void> tarea = new FutureTask<>(() -> {
            rabbit.getConnectionFactory().createConnection().close();
            return null;
        });
        Thread.startVirtualThread(tarea);
        try {
            tarea.get(esperaConexionMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            tarea.cancel(true);
            throw new IllegalStateException("No se obtuvo la conexion al broker en " + esperaConexionMs + " ms", e);
        } catch (InterruptedException e) {
            tarea.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpio la conexion al broker", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("No se pudo conectar al broker", e.getCause());
        }
    }

    /** Cuerpo JSON del contrato, seccion 7. Fecha en UTC con Z y sin fracciones. */
    static String cuerpo(String eventId, Instant ocurridoEn, Long convocatoriaId, String titulo) {
        return "{\"eventId\":\"" + eventId + "\","
                + "\"tipo\":\"ConvocatoriaPublicada\","
                + "\"version\":1,"
                + "\"ocurridoEn\":\"" + ocurridoEn.truncatedTo(ChronoUnit.SECONDS) + "\","
                + "\"datos\":{\"convocatoriaId\":" + convocatoriaId + ",\"titulo\":\"" + escapar(titulo) + "\"}}";
    }

    /** Escapa lo necesario para meter un texto dentro de una cadena JSON. */
    static String escapar(String texto) {
        StringBuilder sb = new StringBuilder();
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
