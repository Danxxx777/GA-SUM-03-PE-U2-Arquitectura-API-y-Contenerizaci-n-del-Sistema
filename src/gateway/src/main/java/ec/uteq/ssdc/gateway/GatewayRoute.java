package ec.uteq.ssdc.gateway;

import java.util.Set;

public record GatewayRoute(String service, Set<String> allowedRoles, boolean publicRoute) {}
