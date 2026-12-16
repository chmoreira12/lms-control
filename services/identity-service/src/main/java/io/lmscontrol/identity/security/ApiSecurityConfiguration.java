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
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.browser-enabled:false}") boolean browser) throws Exception {
        return http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers(HttpMethod.GET, "/actuator/health",
                            "/actuator/health/liveness", "/actuator/health/readiness").permitAll();
                    if (bridge && browser) {
                        auth.requestMatchers(HttpMethod.GET, "/auth/lab/start", "/auth/lab/callback",
                                "/auth/lab/verified", "/auth/lab/denied").permitAll();
                    }
                    auth.anyRequest().denyAll();
                })
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }
}
