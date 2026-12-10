package ec.uteq.ssdc.notificaciones;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/** Almacen en memoria (el servicio no tiene base de datos). Se pierde al reiniciar. */
@Component
public class RepositorioNotificaciones {

    private final Map<String, Notificacion> porEventId = new LinkedHashMap<>();

    /** Guarda la notificacion. Devuelve false si ese eventId ya estaba (entrega repetida). */
    public synchronized boolean agregarSiEsNueva(Notificacion notificacion) {
        return porEventId.putIfAbsent(notificacion.eventId(), notificacion) == null;
    }

    /** page empieza en 1. Orden: la mas reciente primero. */
    public synchronized PaginaDto pagina(int page, int size) {
        List<Notificacion> todas = new ArrayList<>(porEventId.values());
        java.util.Collections.reverse(todas);
        int desde = (int) Math.min((long) (page - 1) * size, todas.size());
        int hasta = Math.min(desde + size, todas.size());
        return new PaginaDto(List.copyOf(todas.subList(desde, hasta)), page, size, todas.size());
    }
}
