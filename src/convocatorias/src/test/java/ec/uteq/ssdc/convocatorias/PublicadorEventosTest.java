package ec.uteq.ssdc.convocatorias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class PublicadorEventosTest {

    @Test
    void elCuerpoSigueElContrato() {
        String cuerpo = PublicadorEventos.cuerpo("3f1c2e8a-9b0d-4a77-8a5e-2c1d6f0b7e11",
                Instant.parse("2026-12-03T15:04:05.789Z"), 1L, "Convocatoria de ejemplo - Software");
        assertEquals("{\"eventId\":\"3f1c2e8a-9b0d-4a77-8a5e-2c1d6f0b7e11\","
                + "\"tipo\":\"ConvocatoriaPublicada\",\"version\":1,"
                + "\"ocurridoEn\":\"2026-12-03T15:04:05Z\","
                + "\"datos\":{\"convocatoriaId\":1,\"titulo\":\"Convocatoria de ejemplo - Software\"}}", cuerpo);
    }

    @Test
    void escapaComillasYSaltosDeLinea() {
        String cuerpo = PublicadorEventos.cuerpo("x", Instant.EPOCH, 2L, "Dice \"hola\"\nadiós\\");
        assertTrue(cuerpo.contains("\"titulo\":\"Dice \\\"hola\\\"\\nadiós\\\\\""));
    }

    @Test
    void siLaConexionNoLlegaATiempoSeResponde503SinEnviarNada() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        ConnectionFactory fabrica = mock(ConnectionFactory.class);
        when(rabbit.getConnectionFactory()).thenReturn(fabrica);
        when(fabrica.createConnection()).thenAnswer(llamada -> {
            Thread.sleep(3000);
            return null;
        });
        PublicadorEventos publicador = new PublicadorEventos(rabbit, 200);

        long inicio = System.nanoTime();
        ErrorProblema error = assertThrows(ErrorProblema.class, () -> publicador.convocatoriaPublicada(1L, "x"));
        long milisegundos = (System.nanoTime() - inicio) / 1_000_000;

        assertEquals(503, error.getStatus());
        assertEquals("broker-no-disponible", error.getTipo());
        assertTrue(milisegundos < 1500, "tardo " + milisegundos + " ms");
        verify(rabbit, never()).invoke(any());
    }
}
