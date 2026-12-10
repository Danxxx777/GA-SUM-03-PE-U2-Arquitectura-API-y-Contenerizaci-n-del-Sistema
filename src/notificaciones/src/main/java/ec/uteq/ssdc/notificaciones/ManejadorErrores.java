package ec.uteq.ssdc.notificaciones;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.http.HttpServletRequest;

/** Errores en formato RFC 9457 con los tipos del catalogo (contrato, seccion 6). */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ErrorProblema.class)
    public ProblemDetail problema(ErrorProblema e, HttpServletRequest solicitud) {
        ProblemDetail problema = crear(e.getStatus(), e.getTipo(), e.getTitulo(), e.getMessage(), solicitud);
        if (e.getErrores() != null) {
            problema.setProperty("errores", e.getErrores());
        }
        return problema;
    }

    /** Un parametro con tipo equivocado (por ejemplo page=abc o un id que no es numero). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail tipoEquivocado(MethodArgumentTypeMismatchException e, HttpServletRequest solicitud) {
        ProblemDetail problema = crear(422, "validacion", "Datos inválidos",
                "El cuerpo o los parámetros de la solicitud no son válidos.", solicitud);
        problema.setProperty("errores", List.of(Map.of("campo", e.getName(), "motivo", "debe ser un número entero")));
        return problema;
    }

    private static ProblemDetail crear(int status, String tipo, String titulo, String detalle,
                                       HttpServletRequest solicitud) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.valueOf(status), detalle);
        problema.setType(URI.create("/errores/" + tipo));
        problema.setTitle(titulo);
        problema.setInstance(URI.create(solicitud.getRequestURI()));
        return problema;
    }
}
