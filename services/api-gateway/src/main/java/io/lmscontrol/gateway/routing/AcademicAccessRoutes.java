package io.lmscontrol.gateway.routing;

import java.net.URI;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lms.gateway.access-enabled", havingValue = "true")
class AcademicAccessRoutes {
    @Bean
    RouteLocator academicAccessRoute(RouteLocatorBuilder builder,
            @Value("${lms.gateway.academic-url}") URI academic,
            @Value("${lms.gateway.academic-secret}") String secret,
            @Value("${lms.gateway.category-read-enabled:false}") boolean categories,
            @Value("${lms.gateway.category-write-enabled:false}") boolean writes) {
        if (!secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid lab academic credential");
        String[] paths = categories ? new String[]{"/api/v1/access/check", "/api/v1/categories"}
                : new String[]{"/api/v1/access/check"};
        GatewayFilter boundary = (exchange, chain) -> {
                    var uri = exchange.getRequest().getURI();
                    if (!"http".equals(uri.getScheme()) || !"localhost".equals(uri.getHost())
                            || uri.getPort() != 18083
                            || ("/api/v1/access/check".equals(uri.getPath()) && uri.getRawQuery() != null)) {
                        exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                        return exchange.getResponse().setComplete();
                    }
                    var request = exchange.getRequest().mutate().headers(headers -> {
                        for (String name : new ArrayList<>(headers.headerNames())) {
                            String lower = name.toLowerCase(Locale.ROOT);
                            if ((lower.startsWith("x-lms-") && !lower.equals("x-lms-csrf")) || lower.startsWith("x-forwarded-")
                                    || lower.equals("forwarded") || lower.startsWith("x-actor-")
                                    || lower.startsWith("x-user-") || lower.equals("authorization")) headers.remove(name);
                        }
                        headers.set("X-LMS-Gateway-Academic-Secret", secret);
                    }).build();
                    return chain.filter(exchange.mutate().request(request).build());
                };
        var routes = builder.routes().route("academic-read", route -> route.path(paths)
                .and().method(HttpMethod.GET).filters(f -> f.filter(boundary).removeResponseHeader("Set-Cookie"))
                .metadata("response-timeout", 40000).uri(academic));
        if (categories && writes) {
            routes.route("category-operations", r -> r.path("/api/v1/categories/operations")
                    .and().method(HttpMethod.GET, HttpMethod.POST)
                    .filters(f -> f.filter(boundary).removeResponseHeader("Set-Cookie"))
                    .metadata("response-timeout", 60000).uri(academic));
        }
        return routes.build();
    }
}
