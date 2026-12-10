package ec.uteq.ssdc.gateway;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {
    private String jwtIssuer = "ssdc-identidad";
    private int timeoutSeconds = 3;
    private int circuitBreakerFailures = 5;
    private int circuitBreakerWindowSeconds = 30;
    private int circuitBreakerOpenSeconds = 15;
    private int limitPerMinute = 60;
    private int loginLimitPerMinute = 10;
    private Map<String, String> services = new HashMap<>();

    public String getJwtIssuer() { return jwtIssuer; }
    public void setJwtIssuer(String jwtIssuer) { this.jwtIssuer = jwtIssuer; }
    public int getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    public int getCircuitBreakerFailures() { return circuitBreakerFailures; }
    public void setCircuitBreakerFailures(int value) { this.circuitBreakerFailures = value; }
    public int getCircuitBreakerWindowSeconds() { return circuitBreakerWindowSeconds; }
    public void setCircuitBreakerWindowSeconds(int value) { this.circuitBreakerWindowSeconds = value; }
    public int getCircuitBreakerOpenSeconds() { return circuitBreakerOpenSeconds; }
    public void setCircuitBreakerOpenSeconds(int value) { this.circuitBreakerOpenSeconds = value; }
    public int getLimitPerMinute() { return limitPerMinute; }
    public void setLimitPerMinute(int limitPerMinute) { this.limitPerMinute = limitPerMinute; }
    public int getLoginLimitPerMinute() { return loginLimitPerMinute; }
    public void setLoginLimitPerMinute(int value) { this.loginLimitPerMinute = value; }
    public Map<String, String> getServices() { return services; }
    public void setServices(Map<String, String> services) { this.services = services; }
}
