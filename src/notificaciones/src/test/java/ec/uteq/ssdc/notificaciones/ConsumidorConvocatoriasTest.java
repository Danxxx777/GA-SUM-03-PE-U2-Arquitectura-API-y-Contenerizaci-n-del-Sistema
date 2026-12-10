package ec.uteq.ssdc.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import com.rabbitmq.client.Channel;

class ConsumidorConvocatoriasTest {

    private static final String EVENTO = "{\"eventId\":\"3f1c2e8a\",\"tipo\":\"ConvocatoriaPublicada\","
            + "\"version\":1,\"ocurridoEn\":\"2026-12-04T15:04:05Z\","
            + "\"datos\":{\"convocatoriaId\":1,\"titulo\":\"Convocatoria de ejemplo - Software\"}}";

    private RepositorioNotificaciones repositorio;
    private ConsumidorConvocatorias consumidor;
    private Channel canal;

    @BeforeEach
    void preparar() {
        repositorio = new RepositorioNotificaciones();
        consumidor = new ConsumidorConvocatorias(repositorio, 0);
        canal = mock(Channel.class);
    }

    private static Message mensaje(String cuerpo, long etiqueta) {
        MessageProperties propiedades = new MessageProperties();
        propiedades.setDeliveryTag(etiqueta);
        return new Message(cuerpo.getBytes(StandardCharsets.UTF_8), propiedades);
    }

    @Test
    void unEventoValidSeGuardaYSeConfirma() throws IOException {
        consumidor.recibir(mensaje(EVENTO, 7), canal);

        verify(canal).basicAck(7, false);
        PaginaDto pagina = repositorio.pagina(1, 10);
        assertEquals(1, pagina.total());
        Notificacion n = pagina.items().get(0);
        assertEquals("3f1c2e8a", n.eventId());
        assertEquals(1L, n.convocatoriaId());
        assertEquals("Convocatoria de ejemplo - Software", n.titulo());
    }

    @Test
    void unEventIdRepetidoSeConfirmaPeroNoSeGuardaDeNuevo() throws IOException {
        consumidor.recibir(mensaje(EVENTO, 1), canal);
        consumidor.recibir(mensaje(EVENTO, 2), canal);

        verify(canal).basicAck(1, false);
        verify(canal).basicAck(2, false);
        assertEquals(1, repositorio.pagina(1, 10).total());
    }

    @Test
    void unMensajeInvalidoSeRechazaSinReencolarTrasTresIntentos() throws IOException {
        RepositorioNotificaciones roto = mock(RepositorioNotificaciones.class);
        doThrow(new IllegalStateException("fallo")).when(roto).agregarSiEsNueva(any());
        ConsumidorConvocatorias conRotura = new ConsumidorConvocatorias(roto, 0);

        conRotura.recibir(mensaje(EVENTO, 9), canal);

        verify(roto, times(3)).agregarSiEsNueva(any());
        verify(canal).basicReject(9, false);
        verify(canal, never()).basicAck(9, false);
    }

    @Test
    void unCuerpoQueNoEsJsonVaALaColaDeFallidos() throws IOException {
        consumidor.recibir(mensaje("esto no es json", 5), canal);

        verify(canal).basicReject(5, false);
        verify(canal, never()).basicAck(5, false);
        assertEquals(0, repositorio.pagina(1, 10).total());
    }

    @Test
    void laListaPaginaYMuestraLaMasRecientePrimero() {
        for (int i = 1; i <= 3; i++) {
            repositorio.agregarSiEsNueva(new Notificacion("e" + i, "ConvocatoriaPublicada", (long) i, "t" + i, "x"));
        }
        PaginaDto pagina = repositorio.pagina(1, 2);
        assertEquals(3, pagina.total());
        assertEquals(2, pagina.items().size());
        assertEquals("e3", pagina.items().get(0).eventId());
        assertEquals(1, repositorio.pagina(2, 2).items().size());
    }

    @Test
    void laPaginaDebeEstarEntreLosLimites() {
        ErrorProblema error = org.junit.jupiter.api.Assertions.assertThrows(ErrorProblema.class,
                () -> NotificacionController.validarPagina(0, 51));
        assertEquals(422, error.getStatus());
        assertEquals(2, error.getErrores().size());
    }
}
