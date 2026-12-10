package ec.uteq.ssdc.convocatorias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConvocatoriaServicioTest {

    private ConvocatoriaRepository repositorio;
    private PublicadorEventos publicador;
    private ConvocatoriaServicio servicio;

    @BeforeEach
    void preparar() {
        repositorio = mock(ConvocatoriaRepository.class);
        publicador = mock(PublicadorEventos.class);
        servicio = new ConvocatoriaServicio(repositorio, publicador);
    }

    @Test
    void publicarCambiaElEstadoYEmiteElEvento() {
        Convocatoria c = new Convocatoria("Software");
        when(repositorio.buscarParaPublicar(1L)).thenReturn(Optional.of(c));

        ConvocatoriaDto resultado = servicio.publicar(1L);

        assertEquals("publicada", resultado.estado());
        verify(publicador).convocatoriaPublicada(any(), anyString());
    }

    @Test
    void siElBrokerFallaElEstadoNoCambia() {
        Convocatoria c = new Convocatoria("Software");
        when(repositorio.buscarParaPublicar(1L)).thenReturn(Optional.of(c));
        doThrow(new ErrorProblema(503, "broker-no-disponible", "Broker no disponible", "caído"))
                .when(publicador).convocatoriaPublicada(any(), anyString());

        ErrorProblema error = assertThrows(ErrorProblema.class, () -> servicio.publicar(1L));

        assertEquals(503, error.getStatus());
        assertFalse(c.estaPublicada());
    }

    @Test
    void publicarDosVecesDa409YNoEmiteOtroEvento() {
        Convocatoria c = new Convocatoria("Software");
        c.marcarPublicada(java.time.OffsetDateTime.now());
        when(repositorio.buscarParaPublicar(1L)).thenReturn(Optional.of(c));

        ErrorProblema error = assertThrows(ErrorProblema.class, () -> servicio.publicar(1L));

        assertEquals(409, error.getStatus());
        assertEquals("ya-publicada", error.getTipo());
        verify(publicador, never()).convocatoriaPublicada(anyLong(), anyString());
    }

    @Test
    void publicarUnaQueNoExisteDa404() {
        when(repositorio.buscarParaPublicar(99L)).thenReturn(Optional.empty());

        ErrorProblema error = assertThrows(ErrorProblema.class, () -> servicio.publicar(99L));

        assertEquals(404, error.getStatus());
        assertEquals("no-encontrado", error.getTipo());
    }

    @Test
    void laPaginaDebeEstarEntreLosLimites() {
        ErrorProblema error = assertThrows(ErrorProblema.class,
                () -> ConvocatoriaController.validarPagina(0, 51));
        assertEquals(422, error.getStatus());
        assertEquals(2, error.getErrores().size());
    }
}
