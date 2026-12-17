package io.lmscontrol.academic.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;

/** Common lab ingress boundary; no caller-supplied actor identity is used. */
public final class GatewayRequest {
    private final String secret;

    public GatewayRequest(String secret) {
        if (secret == null || !secret.matches("[a-f0-9]{64}"))
            throw new IllegalArgumentException("Invalid lab gateway credential");
        this.secret = secret;
    }

    public boolean accepts(HttpServletRequest request) {
        var supplied = Collections.list(request.getHeaders("X-LMS-Gateway-Academic-Secret"));
        return supplied.size() == 1 && MessageDigest.isEqual(secret.getBytes(StandardCharsets.US_ASCII),
                supplied.getFirst().getBytes(StandardCharsets.UTF_8));
    }

    public String token(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        var matches = Arrays.stream(cookies).filter(c -> "LMS_LAB_SESSION".equals(c.getName())).toList();
        return matches.size() == 1 ? matches.getFirst().getValue() : null;
    }
}
