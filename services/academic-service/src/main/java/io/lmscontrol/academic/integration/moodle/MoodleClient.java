package io.lmscontrol.academic.integration.moodle;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static io.lmscontrol.academic.integration.moodle.MoodleIntegrationException.Kind.*;

/** Server-to-server adapter. Only the read-only site probe is supported at this stage. */
public final class MoodleClient {

    private final RestClient client;
    private final URI endpoint;
    private final String token;
    private final JsonMapper json = JsonMapper.builder().build();

    public MoodleClient(URI baseUrl, String token, Duration connectTimeout, Duration readTimeout) {
        if (baseUrl.getHost() == null || baseUrl.getRawUserInfo() != null
                || baseUrl.getRawQuery() != null || baseUrl.getRawFragment() != null
                || !("https".equalsIgnoreCase(baseUrl.getScheme())
                || ("http".equalsIgnoreCase(baseUrl.getScheme())
                && java.util.Set.of("localhost", "127.0.0.1", "moodle.test").contains(baseUrl.getHost())))) {
            throw new IllegalArgumentException("Invalid Moodle base URL; HTTPS is required outside the local lab");
        }
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Moodle service token is required");
        }
        if (connectTimeout.isNegative() || connectTimeout.isZero()
                || readTimeout.isNegative() || readTimeout.isZero()) {
            throw new IllegalArgumentException("Moodle timeouts must be positive");
        }
        this.endpoint = URI.create(baseUrl.toString().replaceAll("/+$", "") + "/webservice/rest/server.php");
        this.token = token;
        var http = HttpClient.newBuilder().connectTimeout(connectTimeout)
                .followRedirects(HttpClient.Redirect.NEVER).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeout);
        this.client = RestClient.builder().requestFactory(factory).build();
    }

    public MoodleSiteInfo getSiteInfo() {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("wstoken", token);
        form.add("wsfunction", "core_webservice_get_site_info");
        form.add("moodlewsrestformat", "json");

        String body;
        try {
            body = client.post().uri(endpoint)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(form)
                    .retrieve()
                    .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                        int status = response.getStatusCode().value();
                        throw new MoodleIntegrationException(
                                status == 401 || status == 403 ? AUTHORIZATION : HTTP_FAILURE);
                    })
                    .body(String.class);
        } catch (MoodleIntegrationException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            throw new MoodleIntegrationException(TRANSPORT_FAILURE);
        } catch (RestClientException ex) {
            throw new MoodleIntegrationException(HTTP_FAILURE);
        }

        if (body == null || body.isBlank()) {
            throw new MoodleIntegrationException(INVALID_RESPONSE);
        }
        JsonNode result;
        try {
            result = json.readTree(body);
        } catch (RuntimeException ex) {
            throw new MoodleIntegrationException(INVALID_RESPONSE);
        }
        if (result == null || !result.isObject()) {
            throw new MoodleIntegrationException(INVALID_RESPONSE);
        }
        // Moodle may return an exception object with HTTP 200.
        if (result.has("exception") || result.has("errorcode")) {
            String code = result.path("errorcode").asText();
            throw new MoodleIntegrationException(switch (code) {
                case "invalidtoken", "accessexception", "nopermissions", "webservice_access_exception" -> AUTHORIZATION;
                default -> REMOTE_REJECTED;
            });
        }
        JsonNode name = result.path("sitename");
        JsonNode url = result.path("siteurl");
        if (!name.isTextual() || name.asText().isBlank() || !url.isTextual() || url.asText().isBlank()) {
            throw new MoodleIntegrationException(INVALID_RESPONSE);
        }
        return new MoodleSiteInfo(name.asText(), url.asText());
    }
}
