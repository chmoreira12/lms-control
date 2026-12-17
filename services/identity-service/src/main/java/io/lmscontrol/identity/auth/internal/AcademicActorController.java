package io.lmscontrol.identity.auth.internal;

import io.lmscontrol.identity.auth.CentralSessionService;
import io.lmscontrol.identity.auth.GrantExchangeException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lab-only private resolution endpoint, never routed by the Gateway. */
@RestController
@ConditionalOnExpression("${lms.bridge.enabled:false} && ${lms.bridge.browser-enabled:false} && ${lms.bridge.session-enabled:false} && ${lms.bridge.gateway-mode:false} && ${lms.bridge.actor-resolution-enabled:false}")
final class AcademicActorController {
    private final CentralSessionService sessions;
    private final String secret;

    AcademicActorController(CentralSessionService sessions,
            @Value("${lms.bridge.academic-secret}") String secret) {
        if (!secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid academic client credential");
        this.sessions = sessions;
        this.secret = secret;
    }

    @PostMapping(value = "/internal/v1/academic/actor", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    ResponseEntity<?> resolve(HttpServletRequest request) {
        var supplied = Collections.list(request.getHeaders("X-LMS-Academic-Secret"));
        if (supplied.size() != 1 || !MessageDigest.isEqual(secret.getBytes(StandardCharsets.US_ASCII),
                supplied.getFirst().getBytes(StandardCharsets.UTF_8))) {
            return response(HttpStatus.UNAUTHORIZED);
        }
        var fields = request.getParameterMap();
        if (request.getQueryString() != null || fields.size() != 1 || !fields.containsKey("token")
                || fields.get("token").length != 1) {
            return response(HttpStatus.BAD_REQUEST);
        }
        try {
            var actor = sessions.authenticate(fields.get("token")[0]);
            // Never return the Moodle authority handle or central token.
            return ResponseEntity.ok().header("Cache-Control", "no-store").body(Map.of(
                    "actorId", actor.userId(), "scope", actor.scope().name()));
        } catch (GrantExchangeException ex) {
            return response(ex.kind() == GrantExchangeException.Kind.INVALID_GRANT
                    ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private ResponseEntity<Void> response(HttpStatus status) {
        return ResponseEntity.status(status).header("Cache-Control", "no-store").build();
    }
}
