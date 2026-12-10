package ec.uteq.ssdc.gateway;

import java.net.URI;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

public final class ProblemResponses {
    private ProblemResponses() {}

    public static ResponseEntity<ProblemDetail> create(
            HttpStatusCode status, String code, String title, String detail, String instance, long retryAfterSeconds) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(code == null || code.isBlank() ? URI.create("about:blank") : URI.create("/errores/" + code));
        problem.setTitle(title);
        problem.setInstance(URI.create(instance));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        if (retryAfterSeconds > 0) {
            headers.set(HttpHeaders.RETRY_AFTER, Long.toString(retryAfterSeconds));
        }
        return new ResponseEntity<>(problem, headers, status);
    }
}
