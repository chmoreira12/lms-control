package io.lmscontrol.gateway.routing;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

@Configuration(proxyBeanMethods = false)
class HealthRoutes {

    @Bean
    RouteLocator downstreamHealthRoutes(RouteLocatorBuilder builder,
            @Value("${lms.gateway.academic-url}") URI academicUrl,
            @Value("${lms.gateway.identity-url}") URI identityUrl) {
        return builder.routes()
                .route("academic-readiness", route -> route.path("/health/academic")
                        .and().method(HttpMethod.GET)
                        .filters(f -> f.setPath("/actuator/health/readiness")
                                .removeRequestHeader("Authorization").removeRequestHeader("Cookie")
                                .removeRequestHeader("X-Actor-Id").removeRequestHeader("X-User-Id")
                                .removeResponseHeader("Set-Cookie"))
                        .uri(academicUrl))
                .route("identity-readiness", route -> route.path("/health/identity")
                        .and().method(HttpMethod.GET)
                        .filters(f -> f.setPath("/actuator/health/readiness")
                                .removeRequestHeader("Authorization").removeRequestHeader("Cookie")
                                .removeRequestHeader("X-Actor-Id").removeRequestHeader("X-User-Id")
                                .removeResponseHeader("Set-Cookie"))
                        .uri(identityUrl))
                .build();
    }
}
