package io.lmscontrol.gateway.routing;

import java.net.URI;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lms.gateway.auth-enabled", havingValue = "true")
class AuthRoutes {
    @Bean
    RouteLocator browserRoutes(RouteLocatorBuilder builder,
            @Value("${lms.gateway.identity-url}") URI identity,
            @Value("${lms.gateway.identity-secret}") String secret) {
        if (!secret.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid lab edge credential");
        }
        GatewayFilter boundary = (exchange, chain) -> {
            var request = exchange.getRequest();
            var uri = request.getURI();
            if (!"http".equals(uri.getScheme()) || !"localhost".equals(uri.getHost()) || uri.getPort() != 18083) {
                exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                return exchange.getResponse().setComplete();
            }
            var sanitized = request.mutate().headers(headers -> {
                for (String name : new ArrayList<>(headers.headerNames())) {
                    String lower = name.toLowerCase(Locale.ROOT);
                    if ((lower.startsWith("x-lms-") && !lower.equals("x-lms-csrf"))
                            || lower.startsWith("x-forwarded-") || lower.equals("forwarded")
                            || lower.startsWith("x-actor-") || lower.startsWith("x-user-")
                            || lower.equals("authorization")) {
                        headers.remove(name);
                    }
                }
                headers.set("X-LMS-Gateway-Secret", secret);
            }).build();
            return chain.filter(exchange.mutate().request(sanitized).build());
        };
        return builder.routes()
                .route("lab-browser-get", route -> route.path("/auth/lab/start", "/auth/lab/callback",
                        "/auth/lab/verified", "/auth/lab/denied", "/auth/lab/session")
                        .and().method(HttpMethod.GET)
                        .filters(f -> f.filter(boundary))
                        .metadata("response-timeout", 35000)
                        .uri(identity))
                .route("lab-browser-logout", route -> route.path("/auth/lab/logout")
                        .and().method(HttpMethod.POST)
                        .filters(f -> f.filter(boundary))
                        .metadata("response-timeout", 15000)
                        .uri(identity))
                .build();
    }
}
