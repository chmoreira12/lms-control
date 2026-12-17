package io.lmscontrol.identity.auth.browser;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Two fixed disposable lab origins. Gateway mode authenticates the proxy independently. */
@Component
final class LabBrowserBoundary {
    private final boolean gateway;
    private final String secret;

    LabBrowserBoundary(@Value("${lms.bridge.gateway-mode:false}") boolean gateway,
            @Value("${lms.bridge.gateway-secret:}") String secret) {
        if (gateway && !secret.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid gateway lab credential");
        }
        this.gateway = gateway;
        this.secret = secret;
    }

    boolean gateway() { return gateway; }

    String origin() { return gateway ? "http://localhost:18083" : "http://localhost:18082"; }

    boolean accepts(HttpServletRequest request) {
        if (!gateway) return LabSessionCookies.canonical(request);
        var supplied = Collections.list(request.getHeaders("X-LMS-Gateway-Secret"));
        return supplied.size() == 1 && MessageDigest.isEqual(secret.getBytes(StandardCharsets.US_ASCII),
                supplied.getFirst().getBytes(StandardCharsets.UTF_8));
    }
}
