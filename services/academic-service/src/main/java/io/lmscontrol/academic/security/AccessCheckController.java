package io.lmscontrol.academic.security;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Identity-only diagnostic. No permission to read or mutate academic records is implied. */
@RestController
@ConditionalOnProperty(name = "lms.access.enabled", havingValue = "true")
final class AccessCheckController {
    private final IdentityActorClient identity;
    private final String gatewaySecret;

    AccessCheckController(@Value("${lms.access.identity-url}") URI origin,
            @Value("${lms.access.identity-secret}") String identitySecret,
            @Value("${lms.access.gateway-secret}") String gatewaySecret) {
        if (!gatewaySecret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid lab gateway credential");
        this.gatewaySecret = gatewaySecret;
        identity = new IdentityActorClient(origin, identitySecret);
    }

    @GetMapping("/api/v1/access/check")
    ResponseEntity<?> check(HttpServletRequest request) {
        var supplied = Collections.list(request.getHeaders("X-LMS-Gateway-Academic-Secret"));
        if (supplied.size() != 1 || !MessageDigest.isEqual(gatewaySecret.getBytes(StandardCharsets.US_ASCII),
                supplied.getFirst().getBytes(StandardCharsets.UTF_8))) {
            return response(HttpStatus.FORBIDDEN);
        }
        if (request.getQueryString() != null) return response(HttpStatus.BAD_REQUEST);
        var cookies = request.getCookies();
        var matches = cookies == null ? java.util.List.<jakarta.servlet.http.Cookie>of()
                : Arrays.stream(cookies).filter(c -> "LMS_LAB_SESSION".equals(c.getName())).toList();
        try {
            var actor = identity.resolve(matches.size() == 1 ? matches.getFirst().getValue() : null);
            return ResponseEntity.ok().header("Cache-Control", "no-store")
                    .body(Map.of("authenticated", true, "scope", actor.scope().toLowerCase(java.util.Locale.ROOT)));
        } catch (IdentityActorClient.Failure ex) {
            return response(ex.denied ? HttpStatus.UNAUTHORIZED : HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private ResponseEntity<Void> response(HttpStatus status) {
        return ResponseEntity.status(status).header("Cache-Control", "no-store").build();
    }
}
