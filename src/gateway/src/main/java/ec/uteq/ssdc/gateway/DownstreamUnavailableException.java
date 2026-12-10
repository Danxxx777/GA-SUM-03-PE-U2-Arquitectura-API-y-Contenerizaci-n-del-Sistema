package ec.uteq.ssdc.gateway;

public class DownstreamUnavailableException extends RuntimeException {
    public DownstreamUnavailableException(String message, Throwable cause) { super(message, cause); }
    public DownstreamUnavailableException(String message) { super(message); }
}
