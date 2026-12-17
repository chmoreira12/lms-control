package io.lmscontrol.identity.integration.moodle;

import io.lmscontrol.identity.auth.GrantRedeemer;
import io.lmscontrol.identity.auth.GrantExchangeException;
import io.lmscontrol.identity.auth.RedeemedActor;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static io.lmscontrol.identity.auth.GrantExchangeException.Kind.*;

/** Lab bridge adapter: explicit single attempt; no automatic replay of a consumed grant. */
public final class MoodleGrantClient implements GrantRedeemer, io.lmscontrol.identity.auth.SessionRevalidator, io.lmscontrol.identity.auth.SessionRevoker, io.lmscontrol.identity.auth.CategoryAuthority, io.lmscontrol.identity.auth.CategoryMutationAuthority {
    private final RestClient client;
    private final URI endpoint;
    private final URI validationEndpoint;
    private final URI revocationEndpoint;
    private final URI categoriesEndpoint;
    private final URI categoryOperationEndpoint;
    private final String secret;
    private final JsonMapper json = JsonMapper.builder().build();

    public MoodleGrantClient(URI origin, String secret, Duration connectTimeout, Duration readTimeout) {
        this(origin, secret, connectTimeout, readTimeout, false);
    }

    MoodleGrantClient(URI origin, String secret, Duration connectTimeout, Duration readTimeout, boolean testLoopback) {
        if (!(testLoopback && "http".equals(origin.getScheme()) && "127.0.0.1".equals(origin.getHost())
                && origin.getPort() > 0 && origin.getRawUserInfo() == null
                && origin.getRawQuery() == null && origin.getRawFragment() == null
                && origin.getPath().isEmpty()) && !URI.create("http://moodle.test:18080").equals(origin)) {
            throw new IllegalArgumentException("Only the configured disposable Moodle lab origin is supported");
        }
        if (secret == null || !secret.matches("[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid lab bridge configuration");
        }
        if (connectTimeout.isZero() || connectTimeout.isNegative()
                || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("Timeouts must be positive");
        }
        this.endpoint = origin.resolve("/local/lmscontrol/redeem.php");
        this.validationEndpoint = origin.resolve("/local/lmscontrol/validate.php");
        this.revocationEndpoint = origin.resolve("/local/lmscontrol/revoke.php");
        this.categoriesEndpoint = origin.resolve("/local/lmscontrol/categories.php");
        this.categoryOperationEndpoint = origin.resolve("/local/lmscontrol/category_operation.php");
        this.secret = secret;
        var http = HttpClient.newBuilder().connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public RedeemedActor redeem(String code, String verifier) {
        if (code == null || !code.matches("[a-f0-9]{64}") || verifier == null
                || !verifier.matches("[A-Za-z0-9._~-]{43,128}")) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("code", code);
        form.add("verifier", verifier);
        return parseActor(post(endpoint, form));
    }

    @Override
    public void verify(RedeemedActor expected) {
        if (expected == null || !expected.expiresAt().isAfter(java.time.Instant.now())) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("handle", expected.handle());
        String body = post(validationEndpoint, form);
        try {
            JsonNode node = json.readTree(body);
            if (node == null || !node.isObject() || node.size() != 3
                    || !node.path("userid").isIntegralNumber() || !node.path("userid").canConvertToLong()
                    || !node.path("scope").isTextual() || !node.path("expires_at").isIntegralNumber()
                    || !node.path("expires_at").canConvertToLong()) {
                throw new GrantExchangeException(INVALID_RESPONSE);
            }
            if (node.path("userid").asLong() != expected.userId()
                    || !node.path("scope").asText().equals(expected.scope().name().toLowerCase(java.util.Locale.ROOT))
                    || node.path("expires_at").asLong() != expected.expiresAt().getEpochSecond()
                    || !expected.expiresAt().isAfter(java.time.Instant.now())) {
                throw new GrantExchangeException(INVALID_GRANT);
            }
        } catch (GrantExchangeException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new GrantExchangeException(INVALID_RESPONSE);
        }
    }

    @Override
    public void revoke(String handle) {
        if (handle == null || !handle.matches("[a-f0-9]{64}")) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("handle", handle);
        String body = post(revocationEndpoint, form);
        try {
            var node = json.readTree(body);
            if (node == null || !node.isObject() || node.size() != 1
                    || !node.path("revoked").isBoolean() || !node.path("revoked").asBoolean()) {
                throw new GrantExchangeException(INVALID_RESPONSE);
            }
        } catch (RuntimeException ex) {
            throw new GrantExchangeException(INVALID_RESPONSE);
        }
    }

    @Override
    public JsonNode page(RedeemedActor actor, long after) {
        if (after < 0 || after > 9_999_999_999L || !actor.expiresAt().isAfter(java.time.Instant.now())) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("handle", actor.handle());
        form.add("after", Long.toString(after));
        String body = post(categoriesEndpoint, form);
        try {
            JsonNode node = json.readTree(body);
            if (node == null || !node.isObject() || node.size() != 2
                    || !node.path("items").isArray() || node.path("items").size() > 50
                    || !node.has("nextAfter")) {
                throw new GrantExchangeException(INVALID_RESPONSE);
            }
            return node;
        } catch (RuntimeException ex) {
            throw new GrantExchangeException(INVALID_RESPONSE);
        }
    }

    @Override
    public JsonNode operation(RedeemedActor actor, String field, String value) {
        if (!java.util.Set.of("command", "operationId").contains(field) || value == null
                || value.length() > 2048 || !actor.expiresAt().isAfter(java.time.Instant.now())) {
            throw new GrantExchangeException(INVALID_GRANT);
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("handle", actor.handle());
        form.add(field, value);
        String body = post(categoryOperationEndpoint, form);
        try {
            JsonNode node = json.readTree(body);
            if (node == null || !node.isObject() || node.size() != 3
                    || !node.path("operationId").isTextual() || !node.path("status").isTextual()
                    || !java.util.Set.of("SUCCEEDED", "REJECTED", "UNKNOWN").contains(node.path("status").asText())
                    || !node.has("categoryId")) throw new GrantExchangeException(INVALID_RESPONSE);
            return node;
        } catch (RuntimeException ex) {
            throw new GrantExchangeException(INVALID_RESPONSE);
        }
    }

    private String post(URI target, LinkedMultiValueMap<String, String> form) {
        try {
            return client.post().uri(target)
                    .header("X-LMS-Bridge-Secret", secret)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                        throw new GrantExchangeException(switch (response.getStatusCode().value()) {
                            case 401 -> SERVICE_DENIED;
                            case 403 -> INVALID_GRANT;
                            default -> UNAVAILABLE;
                        });
                    })
                    .body(String.class);
        } catch (GrantExchangeException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new GrantExchangeException(UNAVAILABLE);
        }
    }

    private RedeemedActor parseActor(String body) {
        try {
            JsonNode node = json.readTree(body);
            if (node == null || !node.isObject() || node.size() != 4
                    || !node.path("userid").isIntegralNumber()
                    || !node.path("userid").canConvertToLong()
                    || !node.path("scope").isTextual()
                    || !node.path("handle").isTextual()
                    || !node.path("expires_at").isIntegralNumber()
                    || !node.path("expires_at").canConvertToLong()) {
                throw new GrantExchangeException(INVALID_RESPONSE);
            }
            long id = node.path("userid").asLong();
            var scope = switch (node.path("scope").asText()) {
                case "system" -> RedeemedActor.Scope.SYSTEM;
                case "category" -> RedeemedActor.Scope.CATEGORY;
                default -> throw new GrantExchangeException(INVALID_RESPONSE);
            };
            var expiry = java.time.Instant.ofEpochSecond(node.path("expires_at").asLong());
            if (!expiry.isAfter(java.time.Instant.now()) || expiry.isAfter(java.time.Instant.now().plusSeconds(905))) {
                throw new GrantExchangeException(INVALID_RESPONSE);
            }
            return new RedeemedActor(id, scope, node.path("handle").asText(), expiry);
        } catch (RuntimeException ex) {
            throw new GrantExchangeException(INVALID_RESPONSE);
        }
    }
}
