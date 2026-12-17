package io.lmscontrol.identity.auth.browser;

import io.lmscontrol.identity.auth.LoginTransactionService;
import io.lmscontrol.identity.auth.CentralSessionService;
import io.lmscontrol.identity.auth.SessionRevoker;
import org.springframework.beans.factory.ObjectProvider;
import io.lmscontrol.identity.auth.SessionRevalidator;
import io.lmscontrol.identity.auth.GrantExchangeException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Opt-in HTTP-only disposable lab flow. Session issuance requires a separate explicit flag. */
@RestController
@ConditionalOnExpression("${lms.bridge.enabled:false} && ${lms.bridge.browser-enabled:false}")
final class LabBrowserController {
    private static final String COOKIE = "LMS_LAB_BINDING";
    private static final String CALLBACK = "/auth/lab/callback";
    private final LoginTransactionService transactions;
    private final SessionRevalidator revalidator;
    private final BrowserAuthorizationRequest authorization;
    private final ObjectProvider<CentralSessionService> sessions;
    private final SessionRevoker revoker;
    private final LabBrowserBoundary boundary;
    private final boolean ui;

    LabBrowserController(LoginTransactionService transactions, SessionRevalidator revalidator,
            @Value("${lms.bridge.secret}") String secret,
            ObjectProvider<CentralSessionService> sessions, SessionRevoker revoker, LabBrowserBoundary boundary,
            @Value("${lms.bridge.ui-enabled:false}") boolean ui) {
        this.transactions = transactions;
        this.revalidator = revalidator;
        this.authorization = new BrowserAuthorizationRequest(secret);
        this.sessions = sessions;
        this.revoker = revoker;
        this.boundary = boundary;
        this.ui = ui;
    }

    @GetMapping("/auth/lab/start")
    ResponseEntity<Void> start(HttpServletRequest request) {
        if (!boundary.accepts(request) || request.getQueryString() != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).headers(headers()).build();
        }
        var pending = transactions.begin();
        var target = authorization.authorize(pending.state(), pending.challenge(), Instant.now().plusSeconds(180), boundary.gateway());
        var headers = headers();
        headers.setLocation(target);
        headers.add(HttpHeaders.SET_COOKIE, cookie(pending.browserBinding(), 180).toString());
        return ResponseEntity.status(HttpStatus.SEE_OTHER).headers(headers).build();
    }

    @GetMapping(CALLBACK)
    ResponseEntity<Void> callback(HttpServletRequest request) {
        if (!boundary.accepts(request)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).headers(headers()).build();
        }
        boolean verified = false;
        var service = sessions.getIfAvailable();
        CentralSessionService.IssuedSession issued = null;
        var fields = request.getParameterMap();
        if (fields.size() == 2 && fields.containsKey("state") && fields.containsKey("code")
                && fields.get("state").length == 1 && fields.get("code").length == 1) {
            var cookies = request.getCookies();
            var bindings = cookies == null ? new Cookie[0] : Arrays.stream(cookies)
                    .filter(c -> COOKIE.equals(c.getName())).toArray(Cookie[]::new);
            if (bindings.length == 1) {
                try {
                    var actor = transactions.complete(fields.get("state")[0], bindings[0].getValue(), fields.get("code")[0]);
                    if (service == null) {
                        revalidator.verify(actor);
                    } else {
                        String previous = LabSessionCookies.token(request);
                        if (previous != null) service.revoke(previous, revoker);
                        issued = service.issue(actor);
                    }
                    verified = true;
                } catch (GrantExchangeException ex) {
                    // Deliberately no credential, actor or upstream details in response/logs.
                }
            }
        }
        var headers = headers();
        headers.setLocation(URI.create(verified ? "/auth/lab/verified" : "/auth/lab/denied"));
        // Do not erase another active transaction on an invalid callback.
        if (verified) headers.add(HttpHeaders.SET_COOKIE, cookie("", 0).toString());
        if (issued != null) {
            long seconds = Math.max(0, Duration.between(Instant.now(), issued.expiresAt()).toSeconds());
            headers.add(HttpHeaders.SET_COOKIE, LabSessionCookies.cookie(issued.token(), seconds, boundary.gateway()).toString());
        }
        return ResponseEntity.status(HttpStatus.SEE_OTHER).headers(headers).build();
    }

    @GetMapping("/auth/lab/verified")
    ResponseEntity<String> verified(HttpServletRequest request) {
        if (ui && boundary.gateway() && sessions.getIfAvailable() != null) {
            if (!boundary.accepts(request) || request.getQueryString() != null)
                return ResponseEntity.badRequest().headers(headers()).build();
            var headers = headers();
            headers.setLocation(URI.create("/ui/"));
            return ResponseEntity.status(HttpStatus.SEE_OTHER).headers(headers).build();
        }
        return result(request, sessions.getIfAvailable() == null
                ? "Pagina de teste da troca de autorizacao. Nao representa uma sessao autenticada."
                : "Retorno da autorizacao. Consulte a sessao para confirmar o acesso.");
    }

    @GetMapping("/auth/lab/denied")
    ResponseEntity<String> denied(HttpServletRequest request) {
        return result(request, "Autorizacao nao confirmada. Inicie uma nova transacao.");
    }

    private ResponseEntity<String> result(HttpServletRequest request, String message) {
        if (!boundary.accepts(request) || request.getQueryString() != null) {
            return ResponseEntity.badRequest().headers(headers()).build();
        }
        return ResponseEntity.ok().headers(headers())
                .contentType(org.springframework.http.MediaType.TEXT_PLAIN).body(message);
    }


    private static ResponseCookie cookie(String value, int maxAge) {
        // Secure is intentionally false ONLY for loopback HTTP lab; production flow must use TLS.
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(false).sameSite("Lax")
                .path(CALLBACK).maxAge(Duration.ofSeconds(maxAge)).build();
    }

    private static HttpHeaders headers() {
        var headers = new HttpHeaders();
        headers.setCacheControl("no-store");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'; base-uri 'none'");
        return headers;
    }
}
