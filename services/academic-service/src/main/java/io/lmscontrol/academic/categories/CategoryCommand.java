package io.lmscontrol.academic.categories;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

record CategoryCommand(UUID id, String action, String json, String hash) {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    static UUID key(String value) {
        if (value == null || !value.matches("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}"))
            throw new IllegalArgumentException("Invalid operation ID");
        return UUID.fromString(value);
    }

    static CategoryCommand parse(String raw) {
        try {
            if (raw == null || raw.length() > 2048) throw new IllegalArgumentException();
            var node = JSON.readTree(raw);
            if (!node.isObject() || !node.path("action").isTextual() || !node.path("operationId").isTextual())
                throw new IllegalArgumentException();
            var id = key(node.path("operationId").asText());
            String action = node.path("action").asText();
            List<String> keys = switch (action) {
                case "CREATE" -> List.of("operationId", "action", "parentId", "name");
                case "RENAME" -> List.of("operationId", "action", "categoryId", "name");
                case "MOVE" -> List.of("operationId", "action", "categoryId", "parentId");
                case "VISIBILITY" -> List.of("operationId", "action", "categoryId", "visible");
                default -> throw new IllegalArgumentException();
            };
            if (node.size() != keys.size() || keys.stream().anyMatch(k -> !node.has(k))) throw new IllegalArgumentException();
            for (String field : List.of("categoryId", "parentId")) {
                if (!node.has(field)) continue;
                JsonNode value = node.path(field);
                if (!value.isIntegralNumber() || !value.canConvertToLong()
                        || value.asLong() < (field.equals("parentId") ? 0 : 1) || value.asLong() > 9_999_999_999L)
                    throw new IllegalArgumentException();
            }
            if (node.has("name")) {
                String name = node.path("name").asText();
                if (!node.path("name").isTextual() || name.isBlank() || !name.equals(name.strip())
                        || name.codePointCount(0, name.length()) > 100
                        || name.codePoints().anyMatch(c -> c == '<' || c == '>' || c < 32 || c == 127))
                    throw new IllegalArgumentException();
            }
            if (node.has("visible") && !node.path("visible").isBoolean()) throw new IllegalArgumentException();
            var canonical = JSON.createObjectNode();
            for (String field : keys) canonical.set(field, node.get(field));
            String json = JSON.writeValueAsString(canonical);
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(json.getBytes(StandardCharsets.UTF_8)));
            return new CategoryCommand(id, action, json, hash);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid category command");
        }
    }

    @Override public String toString() { return "CategoryCommand[redacted]"; }
}
