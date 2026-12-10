package ec.uteq.ssdc.identidad;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.servlet.http.HttpServletRequest;

/** Errores en formato RFC 9457 con los tipos del catalogo (contrato, seccion 6). */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ErrorProblema.class)
    public ProblemDetail problema(ErrorProblema e, HttpServletRequest solicitud) {
        return crear(e.getStatus(), e.getTipo(), e.getTitulo(), e.getMessage(), solicitud);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validacion(MethodArgumentNotValidException e, HttpServletRequest solicitud) {
        List<Map<String, String>> errores = e.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of("campo", error.getField(),
                        "motivo", String.valueOf(error.getDefaultMessage())))
                .toList();
        ProblemDetail problema = crear(422, "validacion", "Datos inválidos",
                "El cuerpo o los parámetros de la solicitud no son válidos.", solicitud);
        problema.setProperty("errores", errores);
        return problema;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail cuerpoIlegible(HttpServletRequest solicitud) {
        ProblemDetail problema = crear(422, "validacion", "Datos inválidos",
                "El cuerpo de la solicitud no es un JSON válido.", solicitud);
        problema.setProperty("errores", List.of(Map.of("campo", "cuerpo", "motivo", "JSON inválido")));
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
