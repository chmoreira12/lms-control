package io.lmscontrol.identity.auth;

import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnExpression("${lms.bridge.enabled:false} && ${lms.bridge.browser-enabled:false} && ${lms.bridge.session-enabled:false}")
class CentralSessionConfiguration {
    @Bean
    CentralSessionService centralSessionService(CentralSessionStore store, SessionRevalidator revalidator) {
        return new CentralSessionService(store, revalidator, Clock.systemUTC());
    }
}
