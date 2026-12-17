package io.lmscontrol.academic.categories;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

final class IdentityCategoryClient {
    private final RestClient client;
    private final URI endpoint;
    private final String secret;
    private static final JsonMapper JSON = JsonMapper.builder().build();

    static final class Failure extends RuntimeException {
        final boolean denied;
        Failure(boolean denied) { super("Category authority unavailable or denied"); this.denied = denied; }
    }

    IdentityCategoryClient(URI origin, String secret) {
        if (!java.util.Set.of("http://localhost:18082", "http://identity-service:18082").contains(origin.toString())
                || secret == null || !secret.matches("[a-f0-9]{64}"))
            throw new IllegalArgumentException("Invalid lab category authority configuration");
        this.endpoint = origin.resolve("/internal/v1/academic/categories");
        this.secret = secret;
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(35));
        client = RestClient.builder().requestFactory(factory).build();
    }

    CategoryPage page(String token, long after) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw new Failure(true);
        var form = new LinkedMultiValueMap<String, String>();
        form.add("token", token);
        form.add("after", Long.toString(after));
        try {
            String body = client.post().uri(endpoint).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("X-LMS-Academic-Secret", secret).body(form).retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (req, res) -> {
                        throw new Failure(res.getStatusCode().value() == 403);
                    }).body(String.class);
            return parse(body, after);
        } catch (RestClientException ex) {
            throw new Failure(false);
        }
    }

    static CategoryPage parse(String body, long after) {
        try {
            JsonNode root = JSON.readTree(body);
            if (root == null || !root.isObject() || root.size() != 2 || !root.has("nextAfter")
                    || !root.path("items").isArray() || root.path("items").size() > 50) throw new Failure(false);
            var items = new ArrayList<CategoryPage.Category>();
            long previous = after;
            for (JsonNode node : root.path("items")) {
                if (!node.isObject() || node.size() != 4 || !node.has("parentId") || !id(node.path("id"))
                        || !node.path("name").isTextual() || node.path("name").asText().length() > 1024
                        || !node.path("visible").isBoolean()) throw new Failure(false);
                long id = node.path("id").asLong();
                JsonNode parent = node.path("parentId");
                if (id <= previous || (!parent.isNull() && (!id(parent) || parent.asLong() == id))) throw new Failure(false);
                items.add(new CategoryPage.Category(id, parent.isNull() ? null : parent.asLong(),
                        node.path("name").asText(), node.path("visible").asBoolean()));
                previous = id;
            }
            JsonNode next = root.path("nextAfter");
            if (!next.isNull() && (!id(next) || items.size() != 50 || next.asLong() != previous)) throw new Failure(false);
            return new CategoryPage(items, next.isNull() ? null : next.asLong());
        } catch (RuntimeException ex) {
            throw new Failure(false);
        }
    }

    private static boolean id(JsonNode node) {
        return node.isIntegralNumber() && node.canConvertToLong() && node.asLong() > 0
                && node.asLong() <= 9_999_999_999L;
    }
}
