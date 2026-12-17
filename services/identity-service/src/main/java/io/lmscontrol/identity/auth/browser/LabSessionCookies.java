package io.lmscontrol.identity.auth.browser;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Arrays;
import org.springframework.http.ResponseCookie;

final class LabSessionCookies {
    static final String NAME = "LMS_LAB_SESSION";
    static final String ORIGIN = "http://localhost:18082";

    private LabSessionCookies() {}

    static String token(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        var matches = Arrays.stream(cookies).filter(c -> NAME.equals(c.getName())).toList();
        return matches.size() == 1 ? matches.getFirst().getValue() : null;
    }

    static ResponseCookie cookie(String token, long seconds) {
        // Loopback HTTP only. Production requires TLS and Secure.
        return ResponseCookie.from(NAME, token).httpOnly(true).secure(false)
                .sameSite("Lax").path("/auth/lab").maxAge(Duration.ofSeconds(seconds)).build();
    }

    static boolean canonical(HttpServletRequest request) {
        return "http".equals(request.getScheme()) && "localhost".equals(request.getServerName())
                && request.getServerPort() == 18082;
    }
}
