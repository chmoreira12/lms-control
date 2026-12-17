package io.lmscontrol.gateway.routing;

import java.net.URI;
import java.util.ArrayList;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

/** Public static shell only. Strip all browser credentials before forwarding to static hosting. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lms.gateway.ui-enabled", havingValue = "true")
class FrontendRoutes {
    @Bean
    RouteLocator frontendRoute(RouteLocatorBuilder builder,
            @Value("${lms.gateway.ui-url}") URI origin) {
        if (!URI.create("http://frontend:8080").equals(origin))
            throw new IllegalArgumentException("Invalid disposable UI origin");
        return builder.routes().route("frontend-static", route -> route.path("/ui/**")
                .and().method(HttpMethod.GET).filters(f -> f.filter((exchange, chain) -> {
                    var uri = exchange.getRequest().getURI();
                    if (!"http".equals(uri.getScheme()) || !"localhost".equals(uri.getHost())
                            || uri.getPort() != 18083 || uri.getRawQuery() != null) {
                        exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                        return exchange.getResponse().setComplete();
                    }
                    var clean = exchange.getRequest().mutate().headers(headers -> {
                        for (String name : new ArrayList<>(headers.headerNames())) {
                            if (!java.util.Set.of("accept", "accept-encoding", "user-agent")
                                    .contains(name.toLowerCase(java.util.Locale.ROOT))) headers.remove(name);
                        }
                    }).build();
                    return chain.filter(exchange.mutate().request(clean).build());
                }).removeResponseHeader("Set-Cookie")).uri(origin)).build();
    }
}
