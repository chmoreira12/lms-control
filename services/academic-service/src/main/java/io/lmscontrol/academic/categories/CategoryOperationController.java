package io.lmscontrol.academic.categories;

import io.lmscontrol.academic.security.GatewayRequest;
import io.lmscontrol.academic.security.IdentityActorClient;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@ConditionalOnExpression("${lms.access.enabled:false} && ${lms.access.category-read-enabled:false} && ${lms.access.category-write-enabled:false}")
final class CategoryOperationController {
    private final GatewayRequest gateway;
    private final IdentityActorClient identity;
    private final CategoryMutationService service;

    CategoryOperationController(CategoryOperationJournal journal,
            @Value("${lms.access.identity-url}") URI origin,
            @Value("${lms.access.identity-secret}") String identitySecret,
            @Value("${lms.access.gateway-secret}") String gatewaySecret) {
        gateway = new GatewayRequest(gatewaySecret);
        identity = new IdentityActorClient(origin, identitySecret);
        service = new CategoryMutationService(journal, new IdentityCategoryMutationClient(origin, identitySecret));
    }

    @PostMapping(value="/api/v1/categories/operations", consumes=MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<?> execute(HttpServletRequest request, @RequestBody String body) {
        if (!gateway.accepts(request)
                || !Collections.list(request.getHeaders("Origin")).equals(List.of("http://localhost:18083"))
                || !Collections.list(request.getHeaders("X-LMS-CSRF")).equals(List.of("category-write")))
            return response(HttpStatus.FORBIDDEN);
        if (request.getQueryString() != null) return response(HttpStatus.BAD_REQUEST);
        try {
            var command = CategoryCommand.parse(body);
            String token = gateway.token(request);
            var actor = identity.resolve(token);
            return outcome(service.execute(actor.id(), token, command));
        } catch (IllegalArgumentException ex) {
            return response(HttpStatus.BAD_REQUEST);
        } catch (IdentityActorClient.Failure ex) {
            return response(ex.denied ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE);
        } catch (CategoryMutationService.Conflict ex) {
            return response(HttpStatus.CONFLICT);
        }
    }

    @GetMapping("/api/v1/categories/operations")
    ResponseEntity<?> history(HttpServletRequest request) {
        if (!gateway.accepts(request)) return response(HttpStatus.FORBIDDEN);
        var fields = request.getParameterMap();
        try {
            String token = gateway.token(request);
            var actor = identity.resolve(token);
            if (fields.isEmpty()) return ResponseEntity.ok().header("Cache-Control", "no-store").body(service.recent(actor.id()));
            if (fields.size() != 1 || !fields.containsKey("operationId") || fields.get("operationId").length != 1)
                return response(HttpStatus.BAD_REQUEST);
            return outcome(service.status(actor.id(), token, CategoryCommand.key(fields.get("operationId")[0])));
        } catch (IllegalArgumentException ex) {
            return response(HttpStatus.BAD_REQUEST);
        } catch (IdentityActorClient.Failure ex) {
            return response(ex.denied ? HttpStatus.FORBIDDEN : HttpStatus.SERVICE_UNAVAILABLE);
        } catch (CategoryMutationService.Conflict ex) {
            return response(HttpStatus.NOT_FOUND);
        }
    }
    private ResponseEntity<?> outcome(CategoryOperationJournal.View result) {
        return ResponseEntity.status(java.util.Set.of("PENDING","UNKNOWN").contains(result.status()) ? 202 : 200)
                .header("Cache-Control","no-store").body(result);
    }
    private ResponseEntity<Void> response(HttpStatus status) {
        return ResponseEntity.status(status).header("Cache-Control","no-store").build();
    }
}
