package ec.uteq.ssdc.notificaciones;

import java.util.List;
import java.util.Map;

/** Error del catalogo de la seccion 6 del contrato. */
public class ErrorProblema extends RuntimeException {

    private final int status;
    private final String tipo;
    private final String titulo;
    private final List<Map<String, String>> errores;

    public ErrorProblema(int status, String tipo, String titulo, String detalle) {
        this(status, tipo, titulo, detalle, null);
    }

    public ErrorProblema(int status, String tipo, String titulo, String detalle,
                         List<Map<String, String>> errores) {
        super(detalle);
        this.status = status;
        this.tipo = tipo;
        this.titulo = titulo;
        this.errores = errores;
    }

    public int getStatus() { return status; }
    public String getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
    /** Lista de campo y motivo; solo la llevan los errores de validacion (422). */
    public List<Map<String, String>> getErrores() { return errores; }
}
