package ec.uteq.ssdc.notificaciones;

import java.util.List;

/** Respuesta paginada: items, page (desde 1), size y total (contrato, seccion 8). */
public record PaginaDto(List<Notificacion> items, int page, int size, long total) {
}
