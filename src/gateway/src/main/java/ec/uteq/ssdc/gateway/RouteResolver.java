package ec.uteq.ssdc.gateway;

import java.util.Set;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

@Component
public class RouteResolver {
    private static final Set<String> ADMIN_REVIEWER = Set.of("ADMINISTRADOR", "REVISOR");
    private static final Set<String> EVALUATOR_ADMIN = Set.of("EVALUADOR", "ADMINISTRADOR");

    public GatewayRoute resolve(String path, HttpMethod method) {
        if (path.equals("/api/v1/auth/login") && method == HttpMethod.POST) {
            return new GatewayRoute("identidad", Set.of(), true);
        }
        if (path.equals("/api/v1/auth/refresh") && method == HttpMethod.POST) {
            return new GatewayRoute("identidad", Set.of(), true);
        }
        if ((path.equals("/api/v1/convocatorias") || path.startsWith("/api/v1/convocatorias/")) &&
                (method == HttpMethod.GET || path.matches("/api/v1/convocatorias/[^/]+/publicar") && method == HttpMethod.POST)) {
            Set<String> roles = path.endsWith("/publicar") ? ADMIN_REVIEWER : Set.of();
            return new GatewayRoute("convocatorias", roles, false);
        }
        if (path.equals("/api/v1/notificaciones") && method == HttpMethod.GET) {
            return new GatewayRoute("notificaciones", ADMIN_REVIEWER, false);
        }
        if (path.startsWith("/api/v1/postulaciones")) {
            if (path.endsWith("/estado") && method == HttpMethod.PUT) {
                return new GatewayRoute("postulaciones", Set.of("EVALUADOR"), false);
            }
            if (path.equals("/api/v1/postulaciones") && method == HttpMethod.POST) {
                return new GatewayRoute("postulaciones", Set.of("POSTULANTE"), false);
            }
            if ((path.equals("/api/v1/postulaciones") && method == HttpMethod.GET) ||
                    ((path.matches("/api/v1/postulaciones/[^/]+") ||
                            path.matches("/api/v1/postulaciones/[^/]+/historial")) && method == HttpMethod.GET)) {
                return new GatewayRoute("postulaciones", Set.of(), false);
            }
        }
        if (path.startsWith("/api/v1/evaluaciones/") || path.equals("/api/v1/evaluaciones")) {
            return new GatewayRoute("evaluacion", EVALUATOR_ADMIN, false);
        }
        if ((path.startsWith("/api/v1/auditoria/") || path.equals("/api/v1/auditoria")) && method == HttpMethod.GET) {
            return new GatewayRoute("auditoria", Set.of("ADMINISTRADOR"), false);
        }
        if ((path.startsWith("/api/v1/ia/") || path.equals("/api/v1/ia")) && method == HttpMethod.POST) {
            return new GatewayRoute("ia", ADMIN_REVIEWER, false);
        }
        return null;
    }
}
