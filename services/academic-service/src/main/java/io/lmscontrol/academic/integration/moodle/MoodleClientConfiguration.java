package io.lmscontrol.academic.integration.moodle;

import java.net.URI;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "lms.moodle.enabled", havingValue = "true")
class MoodleClientConfiguration {

    @Bean
    MoodleClient moodleClient(
            @Value("${lms.moodle.base-url}") URI baseUrl,
            @Value("${lms.moodle.token}") String token,
            @Value("${lms.moodle.connect-timeout}") Duration connectTimeout,
            @Value("${lms.moodle.read-timeout}") Duration readTimeout) {
        return new MoodleClient(baseUrl, token, connectTimeout, readTimeout);
    }
}
