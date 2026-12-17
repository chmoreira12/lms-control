package io.lmscontrol.academic.security;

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

    // Fail closed until the Moodle-backed Identity Service is implemented.
    @Bean
    AuthenticationManager authenticationManager() {
        return authentication -> {
            throw new DisabledException("Authentication integration is not enabled");
        };
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http,
            @org.springframework.beans.factory.annotation.Value("${lms.access.enabled:false}") boolean access,
            @org.springframework.beans.factory.annotation.Value("${lms.access.category-read-enabled:false}") boolean categories,
            @org.springframework.beans.factory.annotation.Value("${lms.access.category-write-enabled:false}") boolean writes) throws Exception {
        return http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/liveness",
                            "/actuator/health/readiness").permitAll();
                    if (access) auth.requestMatchers(HttpMethod.GET, "/api/v1/access/check").permitAll();
                    if (access && categories) auth.requestMatchers(HttpMethod.GET, "/api/v1/categories").permitAll();
                    if (access && categories && writes) {
                        auth.requestMatchers(HttpMethod.GET, "/api/v1/categories/operations").permitAll();
                        auth.requestMatchers(HttpMethod.POST, "/api/v1/categories/operations").permitAll();
                    }
                    auth.anyRequest().denyAll();
                })
                .csrf(csrf -> csrf.ignoringRequestMatchers(request -> access && categories && writes
                        && "POST".equals(request.getMethod()) && "/api/v1/categories/operations".equals(request.getServletPath())))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }
}
