package io.lmscontrol.identity.auth.internal;

import io.lmscontrol.identity.auth.CategoryAuthority;
import io.lmscontrol.identity.auth.CentralSessionService;
import io.lmscontrol.identity.auth.GrantExchangeException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Operation-specific authority proxy; not a generic Moodle proxy. */
@RestController
@ConditionalOnExpression("${lms.bridge.enabled:false} && ${lms.bridge.browser-enabled:false} && ${lms.bridge.session-enabled:false} && ${lms.bridge.gateway-mode:false} && ${lms.bridge.actor-resolution-enabled:false} && ${lms.bridge.category-read-enabled:false}")
final class AcademicCategoriesController {
    private final CentralSessionService sessions;
    private final CategoryAuthority authority;
    private final String secret;

    AcademicCategoriesController(CentralSessionService sessions, CategoryAuthority authority,
            @Value("${lms.bridge.academic-secret}") String secret) {
        if (!secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid academic client credential");
        this.sessions = sessions;
        this.authority = authority;
        this.secret = secret;
    }

    @PostMapping(value = "/internal/v1/academic/categories", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    ResponseEntity<?> page(HttpServletRequest request) {
        var supplied = Collections.list(request.getHeaders("X-LMS-Academic-Secret"));
        if (supplied.size() != 1 || !MessageDigest.isEqual(secret.getBytes(StandardCharsets.US_ASCII),
                supplied.getFirst().getBytes(StandardCharsets.UTF_8))) {
            return response(HttpStatus.UNAUTHORIZED);
        }
        var fields = request.getParameterMap();
        if (request.getQueryString() != null || fields.size() != 2 || !fields.containsKey("token")
                || !fields.containsKey("after") || fields.get("token").length != 1 || fields.get("after").length != 1
                || !fields.get("after")[0].matches("0|[1-9][0-9]{0,9}")) {
            return response(HttpStatus.BAD_REQUEST);
        }
        try {
            String token = fields.get("token")[0];
            var actor = sessions.authenticate(token);
            var result = authority.page(actor, Long.parseLong(fields.get("after")[0]));
            // Recheck after reading: a concurrent local logout must deny the response.
            if (!sessions.authenticate(token).equals(actor)) return response(HttpStatus.FORBIDDEN);
            return ResponseEntity.ok().header("Cache-Control", "no-store").body(result);
        } catch (GrantExchangeException ex) {
            return response(ex.kind() == GrantExchangeException.Kind.INVALID_GRANT
                    ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private ResponseEntity<Void> response(HttpStatus status) {
        return ResponseEntity.status(status).header("Cache-Control", "no-store").build();
    }
}
