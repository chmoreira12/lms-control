package io.lmscontrol.academic.categories;

import io.lmscontrol.academic.security.GatewayRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnExpression("${lms.access.enabled:false} && ${lms.access.category-read-enabled:false}")
final class CategoryController {
    private final GatewayRequest gateway;
    private final IdentityCategoryClient authority;

    CategoryController(@Value("${lms.access.identity-url}") URI origin,
            @Value("${lms.access.identity-secret}") String identitySecret,
            @Value("${lms.access.gateway-secret}") String gatewaySecret) {
        this.gateway = new GatewayRequest(gatewaySecret);
        this.authority = new IdentityCategoryClient(origin, identitySecret);
    }

    @GetMapping("/api/v1/categories")
    ResponseEntity<?> page(HttpServletRequest request) {
        if (!gateway.accepts(request)) return response(HttpStatus.FORBIDDEN);
        var fields = request.getParameterMap();
        if (!fields.isEmpty() && (fields.size() != 1 || !fields.containsKey("after")
                || fields.get("after").length != 1 || !fields.get("after")[0].matches("0|[1-9][0-9]{0,9}"))) {
            return response(HttpStatus.BAD_REQUEST);
        }
        long after = fields.isEmpty() ? 0 : Long.parseLong(fields.get("after")[0]);
        try {
            return ResponseEntity.ok().header("Cache-Control", "no-store")
                    .body(authority.page(gateway.token(request), after));
        } catch (IdentityCategoryClient.Failure ex) {
            return response(ex.denied ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE);
        }
    }

    private ResponseEntity<Void> response(HttpStatus status) {
        return ResponseEntity.status(status).header("Cache-Control", "no-store").build();
    }
}
