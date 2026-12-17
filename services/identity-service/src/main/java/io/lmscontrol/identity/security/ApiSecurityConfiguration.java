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
            @org.springframework.beans.factory.annotation.Value("${lms.bridge.session-enabled:false}") boolean sessions) throws Exception {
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
                    auth.anyRequest().denyAll();
                })
                // Only the lab logout has its own strict Origin + custom-header CSRF guard.
                .csrf(csrf -> csrf.ignoringRequestMatchers(request ->
                        bridge && browser && sessions && "POST".equals(request.getMethod())
                        && "/auth/lab/logout".equals(request.getServletPath())))
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }
}
