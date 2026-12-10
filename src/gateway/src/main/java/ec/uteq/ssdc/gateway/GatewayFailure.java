package ec.uteq.ssdc.gateway;

import org.springframework.http.HttpStatus;

public class GatewayFailure extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final String title;
    private final String detail;
    private final long retryAfterSeconds;

    public GatewayFailure(HttpStatus status, String code, String title, String detail) {
        this(status, code, title, detail, 0);
    }

    public GatewayFailure(HttpStatus status, String code, String title, String detail, long retryAfterSeconds) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
        this.detail = detail;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDetail() { return detail; }
    public long getRetryAfterSeconds() { return retryAfterSeconds; }
}
