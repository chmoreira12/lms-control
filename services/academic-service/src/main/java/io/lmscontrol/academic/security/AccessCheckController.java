package io.lmscontrol.academic.security;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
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
    private final GatewayRequest gateway;

    AccessCheckController(@Value("${lms.access.identity-url}") URI origin,
            @Value("${lms.access.identity-secret}") String identitySecret,
            @Value("${lms.access.gateway-secret}") String gatewaySecret) {
        this.gateway = new GatewayRequest(gatewaySecret);
        identity = new IdentityActorClient(origin, identitySecret);
    }

    @GetMapping("/api/v1/access/check")
    ResponseEntity<?> check(HttpServletRequest request) {
        if (!gateway.accepts(request)) {
            return response(HttpStatus.FORBIDDEN);
        }
        if (request.getQueryString() != null) return response(HttpStatus.BAD_REQUEST);
        try {
            var actor = identity.resolve(gateway.token(request));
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
