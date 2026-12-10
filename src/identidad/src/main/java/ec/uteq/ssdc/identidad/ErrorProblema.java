package ec.uteq.ssdc.identidad;

/** Error del catalogo de la seccion 6 del contrato. */
public class ErrorProblema extends RuntimeException {

    private final int status;
    private final String tipo;
    private final String titulo;

    public ErrorProblema(int status, String tipo, String titulo, String detalle) {
        super(detalle);
        this.status = status;
        this.tipo = tipo;
        this.titulo = titulo;
    }

    public int getStatus() { return status; }
    public String getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
}
