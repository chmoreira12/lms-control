package io.lmscontrol.academic.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

/** Resolves server-derived actor on each request; no positive cache or redirects. */
public final class IdentityActorClient {
    public record Actor(long id, String scope) {}
    public static final class Failure extends RuntimeException {
        public final boolean denied;
        Failure(boolean denied) { super("Actor resolution failed"); this.denied = denied; }
    }

    private final RestClient client;
    private final URI endpoint;
    private final String secret;

    public IdentityActorClient(URI origin, String secret) {
        if (!java.util.Set.of("http://localhost:18082", "http://identity-service:18082").contains(origin.toString())
                || !secret.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid lab identity client configuration");
        }
        this.endpoint = origin.resolve("/internal/v1/academic/actor");
        this.secret = secret;
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(15));
        client = RestClient.builder().requestFactory(factory).build();
    }

    public Actor resolve(String token) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw new Failure(true);
        var form = new LinkedMultiValueMap<String, String>();
        form.add("token", token);
        String body;
        try {
            body = client.post().uri(endpoint).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("X-LMS-Academic-Secret", secret).body(form).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (req, res) -> {
                        throw new Failure(res.getStatusCode().value() == 403);
                    }).body(String.class);
        } catch (RestClientException ex) {
            throw new Failure(false);
        }
        try {
            var node = JsonMapper.builder().build().readTree(body);
            if (node == null || !node.isObject() || node.size() != 2 || !node.path("actorId").isIntegralNumber()
                    || !node.path("actorId").canConvertToLong() || node.path("actorId").asLong() <= 0
                    || !node.path("scope").isTextual()
                    || !java.util.Set.of("SYSTEM", "CATEGORY").contains(node.path("scope").asText())) {
                throw new Failure(false);
            }
            return new Actor(node.path("actorId").asLong(), node.path("scope").asText());
        } catch (RuntimeException ex) {
            throw new Failure(false);
        }
    }
}
