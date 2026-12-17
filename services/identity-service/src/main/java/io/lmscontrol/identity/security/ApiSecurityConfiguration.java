package io.lmscontrol.identity.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ApiSecurityConfiguration {

    // Fail closed until the Moodle-backed session bridge is implemented.
    @Bean
    AuthenticationManager authenticationManager() {
        return authentication -> {
            throw new DisabledException("Authentication integration is not enabled");
        };
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.enabled:false}") boolean bridge,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.browser-enabled:false}") boolean browser,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.session-enabled:false}") boolean sessions,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.gateway-mode:false}") boolean gateway,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.actor-resolution-enabled:false}") boolean resolution,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.category-read-enabled:false}") boolean categories,
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.category-write-enabled:false}") boolean writes) throws Exception {
        return http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.GET, "/actuator/health",
                            "/actuator/health/liveness", "/actuator/health/readiness").permitAll();
                    if (bridge && browser) {
                        auth.requestMatchers(HttpMethod.GET, "/auth/lab/start", "/auth/lab/callback",
                                "/auth/lab/verified", "/auth/lab/denied").permitAll();
                    }
                    if (bridge && browser && sessions) {
                        auth.requestMatchers(HttpMethod.GET, "/auth/lab/session").permitAll();
                        auth.requestMatchers(HttpMethod.POST, "/auth/lab/logout").permitAll();
                    }
                    if (bridge && browser && sessions && gateway && resolution) {
                        auth.requestMatchers(HttpMethod.POST, "/internal/v1/academic/actor").permitAll();
                        if (categories) auth.requestMatchers(HttpMethod.POST, "/internal/v1/academic/categories").permitAll();
                        if (categories && writes) auth.requestMatchers(HttpMethod.POST, "/internal/v1/academic/category-operation").permitAll();
                    }
                    auth.anyRequest().denyAll();
                })
                // The exact lab routes below have independent credential/CSRF guards.
                .csrf(csrf -> csrf.ignoringRequestMatchers(request -> {
                    if (!bridge || !browser || !sessions || !"POST".equals(request.getMethod())) return false;
                    String path = request.getServletPath();
                    if ("/auth/lab/logout".equals(path)) return true;
                    if (!gateway || !resolution) return false;
                    if ("/internal/v1/academic/actor".equals(path)) return true;
                    if (!categories) return false;
                    return "/internal/v1/academic/categories".equals(path)
                            || (writes && "/internal/v1/academic/category-operation".equals(path));
                }))
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }
}
