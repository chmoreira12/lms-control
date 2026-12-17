package io.lmscontrol.identity.auth.browser;

import io.lmscontrol.identity.auth.CentralSessionService;
import io.lmscontrol.identity.auth.GrantExchangeException;
import io.lmscontrol.identity.auth.SessionRevoker;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnExpression("${lms.bridge.enabled:false} && ${lms.bridge.browser-enabled:false} && ${lms.bridge.session-enabled:false}")
final class LabSessionController {
    private final CentralSessionService sessions;
    private final SessionRevoker revoker;
    private final LabBrowserBoundary boundary;

    LabSessionController(CentralSessionService sessions, SessionRevoker revoker, LabBrowserBoundary boundary) {
        this.sessions = sessions;
        this.revoker = revoker;
        this.boundary = boundary;
    }

    @GetMapping("/auth/lab/session")
    ResponseEntity<?> session(HttpServletRequest request) {
        if (!boundary.accepts(request) || request.getQueryString() != null) {
            return ResponseEntity.badRequest().headers(headers()).build();
        }
        try {
            var actor = sessions.authenticate(LabSessionCookies.token(request));
            return ResponseEntity.ok().headers(headers()).body(Map.of("authenticated", true,
                    "scope", actor.scope().name().toLowerCase(java.util.Locale.ROOT)));
        } catch (GrantExchangeException ex) {
            if (ex.kind() == GrantExchangeException.Kind.INVALID_GRANT) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).headers(clear()).build();
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).headers(headers()).build();
        }
    }

    @PostMapping("/auth/lab/logout")
    ResponseEntity<Void> logout(HttpServletRequest request) {
        // Exact single Origin and non-simple custom header; no CORS is enabled.
        if (!boundary.accepts(request) || request.getQueryString() != null
                || !Collections.list(request.getHeaders("Origin")).equals(java.util.List.of(boundary.origin()))
                || !Collections.list(request.getHeaders("X-LMS-CSRF")).equals(java.util.List.of("logout"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).headers(headers()).build();
        }
        try {
            sessions.revoke(LabSessionCookies.token(request), revoker);
            return ResponseEntity.noContent().headers(clear()).build();
        } catch (GrantExchangeException ex) {
            // Local token has already been removed. Report unconfirmed remote revocation.
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).headers(clear()).build();
        }
    }

    private static HttpHeaders headers() {
        var headers = new HttpHeaders();
        headers.setCacheControl("no-store");
        headers.set("Referrer-Policy", "no-referrer");
        return headers;
    }

    private HttpHeaders clear() {
        var headers = headers();
        headers.add(HttpHeaders.SET_COOKIE, LabSessionCookies.cookie("", 0, boundary.gateway()).toString());
        return headers;
    }
}
