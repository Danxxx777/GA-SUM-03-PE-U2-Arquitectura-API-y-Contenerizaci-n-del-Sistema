package ec.uteq.ssdc.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayController {
    private final RouteResolver routes;
    private final JwtAuthenticator authenticator;
    private final GatewayForwarder forwarder;
    private final RateLimiter rateLimiter;
    private final GatewayProperties properties;

    public GatewayController(RouteResolver routes, JwtAuthenticator authenticator, GatewayForwarder forwarder,
                             RateLimiter rateLimiter, GatewayProperties properties) {
        this.routes = routes;
        this.authenticator = authenticator;
        this.forwarder = forwarder;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
    }

    @RequestMapping("/api/v1/**")
    public ResponseEntity<?> route(HttpServletRequest request, @RequestBody(required = false) byte[] body) {
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        GatewayRoute route = routes.resolve(request.getRequestURI(), method);
        if (route == null) {
            throw new GatewayFailure(HttpStatus.NOT_FOUND, "no-encontrado",
                    "No encontrado", "La ruta o el recurso no existe.");
        }

        String clientIp = request.getRemoteAddr();
        if (!rateLimiter.allow("general:" + clientIp, properties.getLimitPerMinute())) {
            throw new GatewayFailure(HttpStatus.TOO_MANY_REQUESTS, "limite-superado",
                    "Límite superado", "Se excedió el límite de solicitudes.", 60);
        }
        if (request.getRequestURI().equals("/api/v1/auth/login") &&
                !rateLimiter.allow("login:" + clientIp, properties.getLoginLimitPerMinute())) {
            throw new GatewayFailure(HttpStatus.TOO_MANY_REQUESTS, "limite-superado",
                    "Límite superado", "Se excedió el límite de intentos de inicio de sesión.", 60);
        }

        AuthenticatedUser user = route.publicRoute() ? null : authenticator.authenticate(request.getHeader("Authorization"));
        if (user != null && !route.allowedRoles().isEmpty() && !route.allowedRoles().contains(user.role())) {
            throw new GatewayFailure(HttpStatus.FORBIDDEN, "prohibido",
                    "Prohibido", "El rol no tiene acceso a esta ruta.");
        }
        return forwarder.forward(route, request, body, user);
    }
}
