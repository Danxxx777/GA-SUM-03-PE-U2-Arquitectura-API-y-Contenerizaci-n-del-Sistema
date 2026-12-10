package ec.uteq.ssdc.postulaciones;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
class Problemas {
    @ExceptionHandler(Fallo.class)
    ResponseEntity<ProblemDetail> responder(Fallo error, HttpServletRequest request) {
        var problema = ProblemDetail.forStatusAndDetail(
                org.springframework.http.HttpStatusCode.valueOf(error.estado), error.getMessage());
        problema.setType(URI.create(error.estado == 500 ? "about:blank" : "/errores/" + error.tipo));
        problema.setTitle(error.titulo);
        problema.setInstance(URI.create(request.getRequestURI()));
        if (!error.errores.isEmpty()) {
            problema.setProperty("errores", error.errores);
        }
        var respuesta = ResponseEntity.status(error.estado).contentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (error.estado == 401) {
            respuesta.header("WWW-Authenticate", "Bearer");
        }
        if (error.estado == 503) {
            respuesta.header("Retry-After", "5");
        }
        return respuesta.body(problema);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> archivoGrande(HttpServletRequest request) {
        return responder(Fallo.campo("archivo", "debe pesar como máximo 5 MiB"), request);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MultipartException.class,
            ServletRequestBindingException.class, HttpMediaTypeNotSupportedException.class})
    ResponseEntity<ProblemDetail> malformada(HttpServletRequest request) {
        return responder(new Fallo(400, "solicitud-malformada", "Solicitud mal formada",
                "El cuerpo de la solicitud no se puede leer en el formato esperado."), request);
    }

    @ExceptionHandler({DataAccessResourceFailureException.class, QueryTimeoutException.class,
            CannotCreateTransactionException.class})
    ResponseEntity<ProblemDetail> baseNoDisponible(HttpServletRequest request) {
        return responder(Fallo.noDisponible("La base de datos de postulaciones no responde."), request);
    }

    @ExceptionHandler({java.io.IOException.class, org.springframework.dao.DataAccessException.class})
    ResponseEntity<ProblemDetail> errorInterno(HttpServletRequest request) {
        return responder(new Fallo(500, "", "Error interno del servidor", "Ocurrió un error interno."), request);
    }
}

class Fallo extends RuntimeException {
    final int estado;
    final String tipo;
    final String titulo;
    final List<Map<String, String>> errores;

    Fallo(int estado, String tipo, String titulo, String detalle) {
        this(estado, tipo, titulo, detalle, List.of());
    }

    Fallo(int estado, String tipo, String titulo, String detalle, List<Map<String, String>> errores) {
        super(detalle);
        this.estado = estado;
        this.tipo = tipo;
        this.titulo = titulo;
        this.errores = errores;
    }

    static Fallo campo(String campo, String motivo) {
        return validacion(List.of(Map.of("campo", campo, "motivo", motivo)));
    }

    static Fallo validacion(List<Map<String, String>> errores) {
        return new Fallo(422, "validacion", "Datos inválidos", "La solicitud tiene campos inválidos.", errores);
    }

    static Fallo prohibido() {
        return new Fallo(403, "prohibido", "Acceso prohibido", "Su rol o identidad no tiene acceso a este recurso.");
    }

    static Fallo noEncontrado(String detalle) {
        return new Fallo(404, "no-encontrado", "No encontrado", detalle);
    }

    static Fallo noDisponible(String detalle) {
        return new Fallo(503, "servicio-no-disponible", "Servicio no disponible", detalle);
    }
}
