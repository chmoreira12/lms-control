package io.lmscontrol.identity.integration.moodle;

import io.lmscontrol.identity.auth.GrantRedeemer;
import java.net.URI;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lms.bridge.enabled", havingValue = "true")
class GrantClientConfiguration {
    @Bean
    GrantRedeemer grantRedeemer(@Value("${lms.bridge.origin}") URI origin,
            @Value("${lms.bridge.secret}") String secret,
            @Value("${lms.bridge.connect-timeout}") Duration connectTimeout,
            @Value("${lms.bridge.read-timeout}") Duration readTimeout) {
        return new MoodleGrantClient(origin, secret, connectTimeout, readTimeout);
    }
}
