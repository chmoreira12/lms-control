package io.lmscontrol.gateway.routing;

import java.net.URI;
import java.util.ArrayList;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.route.RouteLocator;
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
            @Value("${lms.gateway.academic-secret}") String secret) {
        if (!secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid lab academic credential");
        return builder.routes().route("academic-access-check", route -> route.path("/api/v1/access/check")
                .and().method(HttpMethod.GET).filters(f -> f.filter((exchange, chain) -> {
                    var uri = exchange.getRequest().getURI();
                    if (!"http".equals(uri.getScheme()) || !"localhost".equals(uri.getHost())
                            || uri.getPort() != 18083 || uri.getRawQuery() != null) {
                        exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                        return exchange.getResponse().setComplete();
                    }
                    var request = exchange.getRequest().mutate().headers(headers -> {
                        for (String name : new ArrayList<>(headers.headerNames())) {
                            String lower = name.toLowerCase(Locale.ROOT);
                            if (lower.startsWith("x-lms-") || lower.startsWith("x-forwarded-")
                                    || lower.equals("forwarded") || lower.startsWith("x-actor-")
                                    || lower.startsWith("x-user-") || lower.equals("authorization")) headers.remove(name);
                        }
                        headers.set("X-LMS-Gateway-Academic-Secret", secret);
                    }).build();
                    return chain.filter(exchange.mutate().request(request).build());
                }).removeResponseHeader("Set-Cookie")).metadata("response-timeout", 20000)
                .uri(academic)).build();
    }
}
