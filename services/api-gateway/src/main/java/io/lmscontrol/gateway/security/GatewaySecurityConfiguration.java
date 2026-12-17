package io.lmscontrol.gateway.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

@Configuration
public class GatewaySecurityConfiguration {

    @Bean
    ReactiveAuthenticationManager authenticationManager() {
        return authentication -> Mono.error(new DisabledException("Authentication integration is not enabled"));
    }

    @Bean
    SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http,
            @org.springframework.beans.factory.annotation.Value("${lms.gateway.auth-enabled:false}") boolean authEnabled,
            @org.springframework.beans.factory.annotation.Value("${lms.gateway.access-enabled:false}") boolean accessEnabled,
            @org.springframework.beans.factory.annotation.Value("${lms.gateway.category-read-enabled:false}") boolean categories,
            @org.springframework.beans.factory.annotation.Value("${lms.gateway.ui-enabled:false}") boolean ui,
            @org.springframework.beans.factory.annotation.Value("${lms.gateway.category-write-enabled:false}") boolean writes) {
        return http
                .authorizeExchange(auth -> {
                    auth.pathMatchers(HttpMethod.GET, "/actuator/health",
                            "/actuator/health/liveness", "/actuator/health/readiness",
                            "/health/academic", "/health/identity").permitAll();
                    if (authEnabled) {
                        auth.pathMatchers(HttpMethod.GET, "/auth/lab/start", "/auth/lab/callback",
                                "/auth/lab/verified", "/auth/lab/denied", "/auth/lab/session").permitAll();
                        auth.pathMatchers(HttpMethod.POST, "/auth/lab/logout").permitAll();
                    }
                    if (authEnabled && accessEnabled) auth.pathMatchers(HttpMethod.GET, "/api/v1/access/check").permitAll();
                    if (authEnabled && accessEnabled && categories) auth.pathMatchers(HttpMethod.GET, "/api/v1/categories").permitAll();
                    if (authEnabled && accessEnabled && categories && ui) auth.pathMatchers(HttpMethod.GET, "/ui/**").permitAll();
                    if (authEnabled && accessEnabled && categories && writes)
                        auth.pathMatchers(HttpMethod.GET, "/api/v1/categories/operations").permitAll()
                            .pathMatchers(HttpMethod.POST, "/api/v1/categories/operations").permitAll();
                    auth.anyExchange().denyAll();
                })
                // Identity applies exact Origin/custom-header CSRF guard on this single route.
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(exchange -> {
                    var request = exchange.getRequest();
                    if (authEnabled && HttpMethod.POST.equals(request.getMethod())
                            && ("/auth/lab/logout".equals(request.getPath().value())
                            || (accessEnabled && categories && writes && "/api/v1/categories/operations".equals(request.getPath().value())))) {
                        return org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult.notMatch();
                    }
                    return java.util.Set.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.TRACE, HttpMethod.OPTIONS)
                            .contains(request.getMethod())
                            ? org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult.notMatch()
                            : org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult.match();
                }))
                .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusServerEntryPoint(HttpStatus.FORBIDDEN)))
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .build();
    }
}
