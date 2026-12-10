package ec.uteq.ssdc.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class RouteResolverTest {
    private final RouteResolver resolver = new RouteResolver();

    @Test
    void loginIsPublicAndTargetsIdentity() {
        GatewayRoute route = resolver.resolve("/api/v1/auth/login", HttpMethod.POST);

        assertThat(route).isNotNull();
        assertThat(route.service()).isEqualTo("identidad");
        assertThat(route.publicRoute()).isTrue();
    }

    @Test
    void publishingRequiresReviewerOrAdministrator() {
        GatewayRoute route = resolver.resolve("/api/v1/convocatorias/7/publicar", HttpMethod.POST);

        assertThat(route).isNotNull();
        assertThat(route.allowedRoles()).containsExactlyInAnyOrder("REVISOR", "ADMINISTRADOR");
    }

    @Test
    void postToAnIndividualApplicationIsNotMapped() {
        assertThat(resolver.resolve("/api/v1/postulaciones/1042", HttpMethod.POST)).isNull();
    }
}
