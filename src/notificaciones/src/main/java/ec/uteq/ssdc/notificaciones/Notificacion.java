package ec.uteq.ssdc.notificaciones;

/** Notificacion guardada al recibir un evento (contrato, seccion 8). Fecha ISO 8601 en UTC con Z. */
public record Notificacion(String eventId, String tipo, Long convocatoriaId, String titulo, String recibidoEn) {
}
