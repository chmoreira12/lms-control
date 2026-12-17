package io.lmscontrol.academic.categories;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

final class IdentityCategoryMutationClient {
    record Receipt(String status, Long categoryId) {}
    private final RestClient client;
    private final URI endpoint;
    private final String secret;
    IdentityCategoryMutationClient(URI origin, String secret) {
        if (!java.util.Set.of("http://localhost:18082", "http://identity-service:18082").contains(origin.toString())
                || !secret.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid authority configuration");
        endpoint = origin.resolve("/internal/v1/academic/category-operation");
        this.secret = secret;
        var transport = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(transport);
        factory.setReadTimeout(Duration.ofSeconds(35));
        client = RestClient.builder().requestFactory(factory).build();
    }

    Receipt execute(String token, CategoryCommand command) {
        return request(token, command.id(), "command", command.json());
    }
    Receipt status(String token, UUID id) {
        return request(token, id, "operationId", id.toString());
    }
    private Receipt request(String token, UUID id, String field, String value) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("token", token);
        form.add(field, value);
        try {
            String body = client.post().uri(endpoint).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("X-LMS-Academic-Secret", secret).body(form).retrieve()
                    .onStatus(s -> !s.is2xxSuccessful(), (req,res) -> { throw new IllegalStateException(); })
                    .body(String.class);
            var node = JsonMapper.builder().build().readTree(body);
            if (node == null || !node.isObject() || node.size() != 3
                    || !id.toString().equals(node.path("operationId").asText()) || !node.has("categoryId"))
                throw new IllegalStateException();
            String status = node.path("status").asText();
            var category = node.path("categoryId");
            if ("SUCCEEDED".equals(status) && category.isIntegralNumber() && category.canConvertToLong()
                    && category.asLong() > 0 && category.asLong() <= 9_999_999_999L)
                return new Receipt(status, category.asLong());
            if (java.util.Set.of("REJECTED", "UNKNOWN").contains(status) && category.isNull())
                return new Receipt(status, null);
            throw new IllegalStateException();
        } catch (RuntimeException ex) {
            // Transport failure, malformed response or revoked authority after dispatch is ambiguous.
            return new Receipt("UNKNOWN", null);
        }
    }
}
