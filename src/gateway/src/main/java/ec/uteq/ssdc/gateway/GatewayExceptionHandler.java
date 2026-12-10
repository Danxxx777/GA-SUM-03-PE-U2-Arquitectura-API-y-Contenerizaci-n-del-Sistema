package ec.uteq.ssdc.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GatewayExceptionHandler {
    @ExceptionHandler(GatewayFailure.class)
    public ResponseEntity<ProblemDetail> handleGatewayFailure(GatewayFailure failure, HttpServletRequest request) {
        return ProblemResponses.create(
                failure.getStatus(), failure.getCode(), failure.getTitle(), failure.getDetail(),
                request.getRequestURI(), failure.getRetryAfterSeconds());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception exception, HttpServletRequest request) {
        return ProblemResponses.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "", "Error interno del servidor",
                "Ocurrió un error interno.", request.getRequestURI(), 0);
    }
}
