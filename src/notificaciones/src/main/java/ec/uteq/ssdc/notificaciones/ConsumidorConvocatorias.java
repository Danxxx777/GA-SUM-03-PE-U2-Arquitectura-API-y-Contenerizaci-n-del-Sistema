package ec.uteq.ssdc.notificaciones;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.rabbitmq.client.Channel;

/**
 * Consume notificaciones.convocatoria-publicada (contrato, seccion 7).
 * Confirmacion manual: ack si se procesa; tres intentos con espera entre ellos y, si todos
 * fallan, reject sin reencolar para que el broker lo mande a la cola de fallidos (DLQ).
 * Un eventId repetido se confirma sin guardarlo otra vez (entrega al menos una vez).
 */
@Component
public class ConsumidorConvocatorias {

    static final String COLA = "notificaciones.convocatoria-publicada";
    static final int INTENTOS = 3;

    private static final Logger log = LoggerFactory.getLogger(ConsumidorConvocatorias.class);

    private final RepositorioNotificaciones repositorio;
    private final long esperaMs;

    public ConsumidorConvocatorias(RepositorioNotificaciones repositorio,
                                   @Value("${notificaciones.espera-ms:1000}") long esperaMs) {
        this.repositorio = repositorio;
        this.esperaMs = esperaMs;
    }

    @RabbitListener(queues = COLA, ackMode = "MANUAL")
    public void recibir(Message mensaje, Channel canal) throws IOException {
        long etiqueta = mensaje.getMessageProperties().getDeliveryTag();
        String cuerpo = new String(mensaje.getBody(), StandardCharsets.UTF_8);

        for (int intento = 1; intento <= INTENTOS; intento++) {
            try {
                Notificacion notificacion = LectorEventos.leer(cuerpo, Instant.now());
                if (repositorio.agregarSiEsNueva(notificacion)) {
                    log.info("Notificacion guardada: evento {} de la convocatoria {}",
                            notificacion.eventId(), notificacion.convocatoriaId());
                } else {
                    log.info("Evento {} repetido: se ignora", notificacion.eventId());
                }
                canal.basicAck(etiqueta, false);
                return;
            } catch (RuntimeException e) {
                log.warn("Intento {} de {} fallido: {}", intento, INTENTOS, e.toString());
                if (intento < INTENTOS) {
                    esperar();
                }
            }
        }
        log.error("Mensaje rechazado tras {} intentos: pasa a la cola de fallidos", INTENTOS);
        canal.basicReject(etiqueta, false);
    }

    private void esperar() {
        try {
            Thread.sleep(esperaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
